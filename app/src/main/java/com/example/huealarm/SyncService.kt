package com.example.huealarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/** Short-lived foreground service that performs the Hue sync, then stops itself. */
class SyncService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val op = intent?.getStringExtra(EXTRA_OP) ?: OP_SYNC
        val label = if (op == OP_MOTION_ON) "Turning motion on…" else "Syncing phone alarm to Hue…"

        createChannel()
        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            notification(label),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )

        val wifiLock = (applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager)
            .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "huealarm:sync")
            .apply { runCatching { acquire() } }

        Thread {
            val result =
                if (op == OP_MOTION_ON) SyncLogic.enableMotion(applicationContext, "Scheduled")
                else SyncLogic.run(applicationContext, "Scheduled")
            Log.i(TAG, "$op result: ${result.message} (changed=${result.changed}, ok=${result.ok})")
            runCatching { if (wifiLock.isHeld) wifiLock.release() }
            stopSelf()
        }.start()

        return START_NOT_STICKY
    }

    private fun notification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Hue Alarm Sync")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setOngoing(true)
            .build()

    private fun createChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Hue sync", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    companion object {
        private const val TAG = "SyncService"
        private const val CHANNEL_ID = "hue_sync"
        private const val NOTIF_ID = 1

        const val EXTRA_OP = "op"
        const val OP_SYNC = "sync"
        const val OP_MOTION_ON = "motion_on"

        fun start(context: Context, op: String = OP_SYNC) {
            val intent = Intent(context, SyncService::class.java).putExtra(EXTRA_OP, op)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
