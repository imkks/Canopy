package com.krish.canopy.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.krish.canopy.MainActivity
import com.krish.canopy.R

/**
 * Home-screen widget: Life Tree streak + one-tap SOS.
 *
 * The app keeps the display values in SharedPreferences "canopy_widget"
 * (keys: "streak" Int, "stage" String) and calls [updateAll] whenever the
 * streak/stage changes. Before the app has ever written them (fresh
 * install, widget added first) we fall back to "Day 1" / "Seedling" so the
 * widget is never blank or shaming.
 *
 * Taps: whole widget -> opens the app; SOS button -> MainActivity with
 * intent extra "route" = "sos" (contract with Lane A/B navigation).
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

        private const val REQUEST_OPEN_APP = 4101
        private const val REQUEST_OPEN_SOS = 4102

        /** Push fresh values from the app and redraw every placed widget. */
        fun publish(context: Context, streakDays: Int, stageLabel: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_STREAK, streakDays.coerceAtLeast(1))
                .putString(KEY_STAGE, stageLabel)
                .apply()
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

            val views = RemoteViews(context.packageName, R.layout.widget_canopy)
            views.setTextViewText(R.id.widget_streak, "Day $streak")
            views.setTextViewText(
                R.id.widget_stage,
                "$stage · your tree is growing"
            )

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
    }
}
