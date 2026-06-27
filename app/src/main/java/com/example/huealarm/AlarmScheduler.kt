package com.example.huealarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_CAPTURE = "com.example.huealarm.CAPTURE"
    const val ACTION_MOTION_ON = "com.example.huealarm.MOTION_ON"
    private const val REQ_CAPTURE = 1001
    private const val REQ_MOTION_ON = 1002

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    fun scheduleCapture(context: Context) {
        val prefs = Prefs(context)
        schedule(context, ACTION_CAPTURE, REQ_CAPTURE, prefs.captureHour, prefs.captureMinute)
    }

    fun scheduleMotionOn(context: Context) {
        val prefs = Prefs(context)
        schedule(context, ACTION_MOTION_ON, REQ_MOTION_ON, prefs.motionOnHour, prefs.motionOnMinute)
    }

    fun cancelCapture(context: Context) = cancel(context, ACTION_CAPTURE, REQ_CAPTURE)
    fun cancelMotionOn(context: Context) = cancel(context, ACTION_MOTION_ON, REQ_MOTION_ON)

    /** Epoch millis of the next scheduled daily capture (today if still ahead, else tomorrow). */
    fun nextCaptureTime(context: Context): Long {
        val prefs = Prefs(context)
        return nextTrigger(prefs.captureHour, prefs.captureMinute)
    }

    private fun schedule(context: Context, action: String, reqCode: Int, hour: Int, minute: Int) {
        if (!canScheduleExact(context)) return
        context.getSystemService(AlarmManager::class.java).setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextTrigger(hour, minute),
            pendingIntent(context, action, reqCode),
        )
    }

    private fun cancel(context: Context, action: String, reqCode: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, action, reqCode))
    }

    private fun pendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiverNew::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun nextTrigger(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) target.add(Calendar.DAY_OF_MONTH, 1)
        return target.timeInMillis
    }
}
