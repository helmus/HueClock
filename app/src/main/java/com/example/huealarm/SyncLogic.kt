package com.example.huealarm

import android.app.AlarmManager
import android.content.Context
import hue.HueClient
import java.util.Calendar

/** Shared sync routine used by both the foreground service and the "Sync now" button. */
object SyncLogic {

    /** Reads the phone's next alarm and writes derived times into the chosen Hue automations. */
    fun run(context: Context): String {
        val prefs = Prefs(context)
        val ip = prefs.bridgeIp ?: return "No bridge IP set"
        val key = prefs.appKey ?: return "Not authenticated"

        val am = context.getSystemService(AlarmManager::class.java)
        val info = am.nextAlarmClock ?: return "No alarm set on phone — nothing to sync"

        val cal = Calendar.getInstance().apply { timeInMillis = info.triggerTime }
        val ah = cal.get(Calendar.HOUR_OF_DAY)
        val am0 = cal.get(Calendar.MINUTE)

        val client = HueClient(ip, key, prefs)
        val results = mutableListOf<String>()

        prefs.wakeId?.let { id ->
            val (h, m) = addMinutes(ah, am0, -prefs.leadMinutes)
            client.setWakeUpTime(id, h, m)
            results += "wake-up → %02d:%02d".format(h, m)
        }
        prefs.motionId?.let { id ->
            val (h, m) = addMinutes(ah, am0, prefs.motionOffset)
            client.setMotionSlotTime(id, 0, h, m)
            results += "motion slot0 → %02d:%02d".format(h, m)
        }

        if (results.isEmpty()) return "No target automation selected"
        return "alarm %02d:%02d → ".format(ah, am0) + results.joinToString(", ")
    }

    fun addMinutes(h: Int, m: Int, delta: Int): Pair<Int, Int> {
        val t = (((h * 60 + m + delta) % 1440) + 1440) % 1440
        return t / 60 to t % 60
    }
}
