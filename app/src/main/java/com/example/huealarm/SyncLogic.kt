package com.example.huealarm

import android.app.AlarmManager
import android.content.Context
import hue.HueClient
import java.util.Calendar

/** Outcome of a sync run, recorded so the UI can show the last decision. */
data class SyncResult(
    val timestamp: Long,
    val source: String,   // "Scheduled" or "On-demand"
    val message: String,
    val changed: Boolean,  // true if any bridge value actually changed
    val ok: Boolean,       // false on error
)

/** Shared sync routine used by both the foreground service and the "Sync now" button. */
object SyncLogic {

    /**
     * Syncs the chosen Hue automations to the phone's next alarm and records the result:
     *  - No alarm (or next alarm is later than tomorrow) → disable the wake-up and motion automations.
     *  - Alarm set for today/tomorrow → enable them and set their times (wake-up = alarm − lead,
     *    motion slot[0] = alarm + offset).
     *
     * The Hue automations are recurring time-of-day triggers with no notion of date, so an alarm
     * further out than tomorrow must be ignored — otherwise we'd arm the wake-up for tomorrow
     * morning at a time meant for a different day.
     */
    fun run(context: Context, source: String): SyncResult {
        val prefs = Prefs(context)
        val result = try {
            doRun(prefs, context, source)
        } catch (e: Exception) {
            SyncResult(now(), source, "error: ${e.message}", changed = false, ok = false)
        }
        prefs.saveLastRun(result)
        return result
    }

    private fun doRun(prefs: Prefs, context: Context, source: String): SyncResult {
        val ip = prefs.bridgeIp ?: return SyncResult(now(), source, "No bridge IP set", false, false)
        val key = prefs.appKey ?: return SyncResult(now(), source, "Not authenticated", false, false)
        if (prefs.wakeId == null && prefs.motionId == null) {
            return SyncResult(now(), source, "No target automation selected", false, false)
        }

        val client = HueClient(ip, key, prefs)
        val info = context.getSystemService(AlarmManager::class.java).nextAlarmClock

        if (info == null || !isTodayOrTomorrow(info.triggerTime)) {
            var changed = false
            prefs.wakeId?.let { id ->
                if (client.isBehaviorEnabled(id) == true) { client.setBehaviorEnabled(id, false); changed = true }
            }
            prefs.motionId?.let { id ->
                if (client.isMotionAreaEnabled(id) == true) { client.setMotionAreaEnabled(id, false); changed = true }
            }
            val why = if (info == null) "No alarm" else "Next alarm is later than tomorrow"
            return SyncResult(now(), source, "$why — disabled wake-up & motion", changed, true)
        }

        val cal = Calendar.getInstance().apply { timeInMillis = info.triggerTime }
        val ah = cal.get(Calendar.HOUR_OF_DAY)
        val am0 = cal.get(Calendar.MINUTE)
        val results = mutableListOf<String>()
        var changed = false

        prefs.wakeId?.let { id ->
            val (h, m) = addMinutes(ah, am0, -prefs.leadMinutes)
            if (client.isBehaviorEnabled(id) != true) { client.setBehaviorEnabled(id, true); changed = true }
            if (client.getBehaviorTimeAt(id, HueClient.WAKE_UP_TIME_PATH) != (h to m)) {
                client.setWakeUpTime(id, h, m); changed = true
            }
            results += "wake-up on → %02d:%02d".format(h, m)
        }
        prefs.motionId?.let { id ->
            val (h, m) = addMinutes(ah, am0, prefs.motionOffset)
            if (client.isMotionAreaEnabled(id) != true) { client.setMotionAreaEnabled(id, true); changed = true }
            if (client.getBehaviorTimeAt(id, HueClient.motionSlotTimePath(0)) != (h to m)) {
                client.setMotionSlotTime(id, 0, h, m); changed = true
            }
            results += "motion on, slot0 → %02d:%02d".format(h, m)
        }

        val alarmFmt = java.text.SimpleDateFormat("EEE d MMM HH:mm", java.util.Locale.getDefault())
        return SyncResult(
            now(), source,
            "alarm ${alarmFmt.format(java.util.Date(info.triggerTime))} → " + results.joinToString(", "),
            changed, true,
        )
    }

    /** Turns the chosen motion automation on (used by the scheduled "motion on" alarm). */
    fun enableMotion(context: Context, source: String): SyncResult {
        val prefs = Prefs(context)
        val result = try {
            val ip = prefs.bridgeIp ?: throw IllegalStateException("No bridge IP set")
            val key = prefs.appKey ?: throw IllegalStateException("Not authenticated")
            val id = prefs.motionId ?: throw IllegalStateException("No motion automation selected")
            val client = HueClient(ip, key, prefs)
            val changed = client.isMotionAreaEnabled(id) != true
            client.setMotionAreaEnabled(id, true)
            SyncResult(now(), source, "Motion turned on", changed, true)
        } catch (e: Exception) {
            SyncResult(now(), source, e.message ?: "error", changed = false, ok = false)
        }
        prefs.saveLastRun(result)
        return result
    }

    /** True if [triggerTime] falls today or tomorrow (i.e. before the start of the day after tomorrow). */
    fun isTodayOrTomorrow(triggerTime: Long): Boolean {
        val startOfDayAfterTomorrow = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 2)
        }
        return triggerTime < startOfDayAfterTomorrow.timeInMillis
    }

    fun addMinutes(h: Int, m: Int, delta: Int): Pair<Int, Int> {
        val t = (((h * 60 + m + delta) % 1440) + 1440) % 1440
        return t / 60 to t % 60
    }

    private fun now() = System.currentTimeMillis()
}
