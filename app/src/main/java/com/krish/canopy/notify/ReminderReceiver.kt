package com.krish.canopy.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.krish.canopy.widget.CanopyWidgetProvider

/**
 * Restores the reminder chain (and refreshes the widget) after events
 * that drop scheduled work: device reboot and app update/reinstall.
 *
 * Manifest (Lane A) should register this receiver for:
 *   android.intent.action.BOOT_COMPLETED
 *   android.intent.action.MY_PACKAGE_REPLACED
 * (plus RECEIVE_BOOT_COMPLETED permission). We still guard on the action
 * here so a stray explicit broadcast can't reschedule unexpectedly.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                ReminderScheduler.rescheduleFromPrefs(context)
                CanopyWidgetProvider.updateAll(context)
            }
        }
    }
}
