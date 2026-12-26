package com.krish.canopy.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.krish.canopy.data.Reminders
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Local-only morning/evening check-in reminders via WorkManager.
 *
 * Design: one [androidx.work.OneTimeWorkRequest] per enabled reminder,
 * delayed until its next occurrence. When it fires, [ReminderWorker]
 * posts the notification and re-enqueues itself for tomorrow, so the
 * chain is self-perpetuating with no server, no exact-alarm permission
 * and no foreground service. WorkManager timing is inexact (may drift by
 * minutes under Doze) — acceptable for a gentle check-in nudge, and the
 * honest trade-off vs. SCHEDULE_EXACT_ALARM policy scrutiny.
 *
 * The last-scheduled [Reminders] are mirrored into SharedPreferences so
 * [ReminderReceiver] can restore the chain after reboot / app update
 * without needing the app's full state store.
 */
object ReminderScheduler {

    const val CHANNEL_ID = "canopy_reminders"
    const val PREFS_NAME = "canopy_reminders"

    const val KIND_MORNING = "morning"
    const val KIND_EVENING = "evening"

    const val KEY_KIND = "kind"

    private const val WORK_MORNING = "canopy_reminder_morning"
    private const val WORK_EVENING = "canopy_reminder_evening"

    private const val KEY_CONFIGURED = "configured"
    private const val KEY_MORNING_ENABLED = "morningEnabled"
    private const val KEY_MORNING_HOUR = "morningHour"
    private const val KEY_MORNING_MINUTE = "morningMinute"
    private const val KEY_EVENING_ENABLED = "eveningEnabled"
    private const val KEY_EVENING_HOUR = "eveningHour"
    private const val KEY_EVENING_MINUTE = "eveningMinute"

    /**
     * Apply [reminders]: persist them, (re)schedule each enabled reminder
     * for its next occurrence, cancel disabled ones. Safe to call on every
     * settings change and on app start.
     */
    fun schedule(context: Context, reminders: Reminders) {
        persist(context, reminders)
        ensureChannel(context)
        scheduleKind(
            context, KIND_MORNING,
            reminders.morningEnabled, reminders.morningHour, reminders.morningMinute,
            ExistingWorkPolicy.REPLACE
        )
        scheduleKind(
            context, KIND_EVENING,
            reminders.eveningEnabled, reminders.eveningHour, reminders.eveningMinute,
            ExistingWorkPolicy.REPLACE
        )
    }

    /** Cancel both reminders and forget the persisted settings. */
    fun cancel(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(WORK_MORNING)
        workManager.cancelUniqueWork(WORK_EVENING)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    /**
     * Re-apply whatever was last persisted (boot / package-replaced).
     * Returns false when nothing was ever scheduled.
     */
    fun rescheduleFromPrefs(context: Context): Boolean {
        val reminders = readPersisted(context) ?: return false
        schedule(context, reminders)
        return true
    }

    /**
     * Called by [ReminderWorker] after firing: queue the same kind for
     * tomorrow. APPEND_OR_REPLACE (not REPLACE) so we never cancel the
     * currently-running worker that is making this call.
     */
    internal fun rescheduleKindFromPrefs(context: Context, kind: String) {
        val reminders = readPersisted(context) ?: return
        when (kind) {
            KIND_MORNING -> scheduleKind(
                context, KIND_MORNING,
                reminders.morningEnabled, reminders.morningHour, reminders.morningMinute,
                ExistingWorkPolicy.APPEND_OR_REPLACE
            )
            KIND_EVENING -> scheduleKind(
                context, KIND_EVENING,
                reminders.eveningEnabled, reminders.eveningHour, reminders.eveningMinute,
                ExistingWorkPolicy.APPEND_OR_REPLACE
            )
        }
    }

    /** True when we may post notifications (always true pre-Android 13). */
    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /** Idempotent channel creation; safe before every post. */
    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Check-in reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "One reminder in the morning, one in the evening, at the times you set"
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** Milliseconds from [nowMillis] until the next [hour]:[minute] local time. */
    internal fun delayUntilNext(hour: Int, minute: Int, nowMillis: Long): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - nowMillis).coerceAtLeast(0L)
    }

    private fun scheduleKind(
        context: Context,
        kind: String,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        policy: ExistingWorkPolicy
    ) {
        val workManager = WorkManager.getInstance(context)
        val workName = if (kind == KIND_MORNING) WORK_MORNING else WORK_EVENING
        if (!enabled) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(
                delayUntilNext(hour, minute, System.currentTimeMillis()),
                TimeUnit.MILLISECONDS
            )
            .setInputData(workDataOf(KEY_KIND to kind))
            .addTag(CHANNEL_ID)
            .build()
        workManager.enqueueUniqueWork(workName, policy, request)
    }

    private fun persist(context: Context, reminders: Reminders) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONFIGURED, true)
            .putBoolean(KEY_MORNING_ENABLED, reminders.morningEnabled)
            .putInt(KEY_MORNING_HOUR, reminders.morningHour)
            .putInt(KEY_MORNING_MINUTE, reminders.morningMinute)
            .putBoolean(KEY_EVENING_ENABLED, reminders.eveningEnabled)
            .putInt(KEY_EVENING_HOUR, reminders.eveningHour)
            .putInt(KEY_EVENING_MINUTE, reminders.eveningMinute)
            .apply()
    }

    private fun readPersisted(context: Context): Reminders? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_CONFIGURED, false)) return null
        return Reminders(
            morningEnabled = prefs.getBoolean(KEY_MORNING_ENABLED, false),
            morningHour = prefs.getInt(KEY_MORNING_HOUR, 8),
            morningMinute = prefs.getInt(KEY_MORNING_MINUTE, 0),
            eveningEnabled = prefs.getBoolean(KEY_EVENING_ENABLED, false),
            eveningHour = prefs.getInt(KEY_EVENING_HOUR, 21),
            eveningMinute = prefs.getInt(KEY_EVENING_MINUTE, 0)
        )
    }
}
