package com.krish.canopy.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import android.widget.RemoteViews
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin
import com.krish.canopy.MainActivity
import com.krish.canopy.R

/**
 * Home-screen widget: the day arc in miniature — streak figure, stage,
 * the hour now on the arc, hard hours when known, one-tap SOS.
 *
 * The app keeps the display values in SharedPreferences "canopy_widget"
 * (keys: "streak" Int, "stage" String, optional "dangerStartHour" /
 * "dangerEndHour" Ints, end exclusive) and calls [updateAll] whenever
 * they change. Before the app has ever written them (fresh install,
 * widget added first) we fall back to "Day 1" / "Seedling" so the
 * widget is never blank or shaming. Hard hours are only ever shown
 * when the app published them; the widget never invents a window.
 *
 * Taps: whole widget -> opens the app; SOS button -> MainActivity with
 * intent extra "route" = "sos".
 */
class CanopyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    companion object {
        const val PREFS_NAME = "canopy_widget"
        const val KEY_STREAK = "streak"
        const val KEY_STAGE = "stage"
        const val KEY_DANGER_START_HOUR = "dangerStartHour"
        const val KEY_DANGER_END_HOUR = "dangerEndHour"

        private const val REQUEST_OPEN_APP = 4101
        private const val REQUEST_OPEN_SOS = 4102

        /** Push fresh values from the app and redraw every placed widget. */
        fun publish(context: Context, streakDays: Int, stageLabel: String) {
            // Leaves any published hard hours untouched.
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_STREAK, streakDays.coerceAtLeast(1))
                .putString(KEY_STAGE, stageLabel)
                .apply()
            updateAll(context)
        }

        /**
         * As [publish], with the user's hard hours when the app knows
         * them (end hour exclusive, e.g. 19 and 22 for 19:00–22:00).
         * Null hours clear any previously published window.
         */
        fun publish(
            context: Context,
            streakDays: Int,
            stageLabel: String,
            dangerStartHour: Int?,
            dangerEndHour: Int?,
        ) {
            val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_STREAK, streakDays.coerceAtLeast(1))
                .putString(KEY_STAGE, stageLabel)
            if (dangerStartHour != null && dangerEndHour != null) {
                editor.putInt(KEY_DANGER_START_HOUR, dangerStartHour)
                editor.putInt(KEY_DANGER_END_HOUR, dangerEndHour)
            } else {
                editor.remove(KEY_DANGER_START_HOUR)
                editor.remove(KEY_DANGER_END_HOUR)
            }
            editor.apply()
            updateAll(context)
        }

        /** Redraw every placed widget from whatever is in prefs now. */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, CanopyWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val views = buildViews(context)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun buildViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            // Tolerate either type being stored, in case the writer changes.
            val streak = try {
                prefs.getInt(KEY_STREAK, 1)
            } catch (e: ClassCastException) {
                prefs.getString(KEY_STREAK, null)?.toIntOrNull() ?: 1
            }.coerceAtLeast(1)
            val stage = try {
                prefs.getString(KEY_STAGE, null)
            } catch (e: ClassCastException) {
                prefs.getInt(KEY_STAGE, 0).takeIf { it > 0 }?.let { "Stage $it" }
            }?.takeIf { it.isNotBlank() } ?: "Seedling"

            val dangerStart = prefs.getInt(KEY_DANGER_START_HOUR, -1)
                .takeIf { it in 0..23 }
            val dangerEnd = prefs.getInt(KEY_DANGER_END_HOUR, -1)
                .takeIf { it in 0..24 }
            val now = LocalTime.now()

            val views = RemoteViews(context.packageName, R.layout.widget_canopy)
            views.setTextViewText(R.id.widget_streak, "Day $streak")
            views.setTextViewText(R.id.widget_stage, stage)
            views.setTextViewText(
                R.id.widget_time,
                now.format(DateTimeFormatter.ofPattern("HH:mm"))
            )
            views.setImageViewBitmap(
                R.id.widget_arc,
                drawDayArc(now, dangerStart, dangerEnd),
            )
            if (dangerStart != null && dangerEnd != null) {
                views.setViewVisibility(R.id.widget_danger, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_danger,
                    "Hard hours %02d:00–%02d:00".format(dangerStart, dangerEnd % 24)
                )
            } else {
                views.setViewVisibility(R.id.widget_danger, View.GONE)
            }

            val openApp = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context,
                    REQUEST_OPEN_APP,
                    openApp,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val openSos = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("route", "sos")
            }
            views.setOnClickPendingIntent(
                R.id.widget_sos,
                PendingIntent.getActivity(
                    context,
                    REQUEST_OPEN_SOS,
                    openSos,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            return views
        }
        /**
         * The arc, 06:00 to 24:00: hairline track, elapsed part in ink,
         * hard hours in the semantic colour, the current hour as an
         * accent dot. Editorial values, matching colors.xml.
         */
        private fun drawDayArc(
            now: LocalTime,
            dangerStartHour: Int?,
            dangerEndHour: Int?,
        ): Bitmap {
            val width = 720
            val height = 192
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val pad = 24f
            val rect = RectF(pad, 16f, width - pad, height * 2f - 48f)

            fun sweep(hour: Float): Float = (hour - 6f) / 18f * 180f
            fun stroke(color: Int, widthPx: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.STROKE
                strokeWidth = widthPx
                strokeCap = Paint.Cap.ROUND
            }

            // Track, then elapsed, then hard hours over both.
            canvas.drawArc(rect, 180f, 180f, false, stroke(0xFFCFC6B4.toInt(), 3f))
            val nowHour = now.hour + now.minute / 60f
            val elapsed = sweep(nowHour).coerceIn(0f, 180f)
            if (elapsed > 0f) {
                canvas.drawArc(rect, 180f, elapsed, false, stroke(0xFF1F1B16.toInt(), 3f))
            }
            if (dangerStartHour != null && dangerEndHour != null) {
                val start = sweep(dangerStartHour.toFloat()).coerceIn(0f, 180f)
                val end = sweep(
                    if (dangerEndHour == 0) 24f else dangerEndHour.toFloat()
                ).coerceIn(0f, 180f)
                if (end > start) {
                    canvas.drawArc(
                        rect, 180f + start, end - start, false,
                        stroke(0xFFB3402A.toInt(), 7f),
                    )
                }
            }

            // Now dot on the arc.
            val angle = Math.toRadians((180f + elapsed).toDouble())
            val cx = rect.centerX() + (rect.width() / 2f * cos(angle)).toFloat()
            val cy = rect.centerY() + (rect.height() / 2f * sin(angle)).toFloat()
            canvas.drawCircle(cx, cy, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFD99A2B.toInt()
                style = Paint.Style.FILL
            })
            return bitmap
        }
    }
}
