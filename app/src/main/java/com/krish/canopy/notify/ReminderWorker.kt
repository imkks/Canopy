package com.krish.canopy.notify

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.krish.canopy.MainActivity

/**
 * Posts one check-in reminder, then queues tomorrow's (self-perpetuating
 * chain — see [ReminderScheduler]). Tapping the notification opens
 * MainActivity with intent extra "route" = "checkin".
 *
 * If notification permission was revoked we skip the post quietly but
 * still reschedule, so re-granting permission revives reminders without
 * the user having to revisit settings.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val kind = inputData.getString(ReminderScheduler.KEY_KIND)
            ?: ReminderScheduler.KIND_EVENING
        val context = applicationContext

        ReminderScheduler.ensureChannel(context)
        if (ReminderScheduler.hasNotificationPermission(context)) {
            postNotification(context, kind)
        }
        ReminderScheduler.rescheduleKindFromPrefs(context, kind)
        return Result.success()
    }

    private fun postNotification(context: Context, kind: String) {
        val morning = kind == ReminderScheduler.KIND_MORNING
        val day = java.time.LocalDate.now().toEpochDay()
        // Plain and specific. The worker only knows morning or evening,
        // so no copy here names a hard hour it does not have.
        val morningCopy = listOf(
            "One line for today" to "What are you protecting today? Write it before the hard hour, not during it",
            "Today's plan" to "Look at your plan now, while the day is still easy to arrange",
            "Start with the body" to "Water and a short walk first. Your first task is on Today",
        )
        val eveningCopy = listOf(
            "Evening check-in" to "Mood, temptation, why and when. Two minutes",
            "Close the day" to "Log today while you remember it. Tomorrow's plan uses this line",
            "One honest line" to "What helped today? Put it in the check-in for the next hard hour",
        )
        val (title, body) = (if (morning) morningCopy else eveningCopy)[(day % 3).toInt()]

        val openCheckIn = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("route", "checkin")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (morning) REQUEST_MORNING else REQUEST_EVENING,
            openCheckIn,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            context, ReminderScheduler.CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_dialog_alert,
                "SOS — ride the urge",
                PendingIntent.getActivity(
                    context,
                    if (morning) REQUEST_SOS_MORNING else REQUEST_SOS_EVENING,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("route", "sos")
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                if (morning) NOTIFICATION_ID_MORNING else NOTIFICATION_ID_EVENING,
                notification
            )
        } catch (e: SecurityException) {
            // Permission revoked between check and post; stay silent.
        }
    }

    private companion object {
        const val REQUEST_MORNING = 4301
        const val REQUEST_EVENING = 4302
        const val REQUEST_SOS_MORNING = 4303
        const val REQUEST_SOS_EVENING = 4304
        const val NOTIFICATION_ID_MORNING = 4401
        const val NOTIFICATION_ID_EVENING = 4402
    }
}
