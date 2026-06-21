package com.example.huealarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiverNew : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Respect the on/off toggle: if disabled, do nothing (e.g. after a reboot).
        if (!Prefs(context).enabled) return

        if (intent.action == AlarmScheduler.ACTION_CAPTURE) {
            SyncService.start(context)
        }
        // Re-arm: one-shot exact alarms must reschedule (next day, or after reboot).
        AlarmScheduler.schedule(context)
    }
}
