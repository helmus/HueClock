package com.example.huealarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiverNew : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        when (intent.action) {
            AlarmScheduler.ACTION_CAPTURE -> {
                if (!prefs.enabled) return
                SyncService.start(context, SyncService.OP_SYNC)
                AlarmScheduler.scheduleCapture(context) // re-arm tomorrow
            }
            AlarmScheduler.ACTION_MOTION_ON -> {
                if (!prefs.motionOnEnabled) return
                SyncService.start(context, SyncService.OP_MOTION_ON)
                AlarmScheduler.scheduleMotionOn(context) // re-arm tomorrow
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                // Restore whichever schedules are enabled after a reboot.
                if (prefs.enabled) AlarmScheduler.scheduleCapture(context)
                if (prefs.motionOnEnabled) AlarmScheduler.scheduleMotionOn(context)
            }
        }
    }
}
