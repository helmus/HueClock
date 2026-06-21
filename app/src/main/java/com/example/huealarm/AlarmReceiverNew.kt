package com.example.huealarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiverNew : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlarmScheduler.ACTION_CAPTURE) {
            SyncService.start(context)
        }
        AlarmScheduler.schedule(context)
    }
}
