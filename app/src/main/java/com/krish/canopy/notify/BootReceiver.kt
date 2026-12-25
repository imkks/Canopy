package com.krish.canopy.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krish.canopy.widget.CanopyWidgetProvider

/**
 * BOOT_COMPLETED receiver (per Lane A manifest contract): WorkManager
 * work survives reboot on its own, but re-applying the persisted
 * reminders here is cheap insurance against a cleared/never-enqueued
 * chain, and the widget gets a fresh streak render for the new day.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleFromPrefs(context)
            CanopyWidgetProvider.updateAll(context)
        }
    }
}
