package com.example.huealarm

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.huealarm.databinding.ActivityMainBinding
import hue.HueClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs
    private val json = Json { ignoreUnknownKeys = true }

    /** True while we set switch state programmatically, so listeners don't fire. */
    private var bindingSwitches = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)

        // targetSdk 35+ forces edge-to-edge; pad the content past the status/nav bars and keyboard.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        restoreUi()

        binding.rowBridge.setOnClickListener {
            startActivity(android.content.Intent(this, BridgeActivity::class.java))
        }
        binding.rowWake.setOnClickListener { pickAutomation(forMotion = false) }
        binding.rowMotion.setOnClickListener { pickAutomation(forMotion = true) }
        binding.rowCaptureTime.setOnClickListener { pickCaptureTime() }
        binding.rowMotionOnTime.setOnClickListener { pickMotionOnTime() }
        binding.btnSyncNow.setOnClickListener { syncNow() }

        // Switches (listeners attached after restoreUi so initial state doesn't trigger them).
        binding.swEnable.setOnCheckedChangeListener { _, checked ->
            if (!bindingSwitches) onSyncSwitch(checked)
        }
        binding.swMotionOn.setOnCheckedChangeListener { _, checked ->
            if (!bindingSwitches) onMotionOnSwitch(checked)
        }

        refreshNextAlarm()
    }

    override fun onResume() {
        super.onResume()
        refreshNextAlarm()
        refreshLastRun()
        // Reflect bridge auth state (it may have changed on the Bridge setup screen).
        binding.tvBridgeStatus.text =
            if (prefs.appKey != null) "Bridge: connected (${prefs.bridgeIp})" else "Bridge: not set up"
    }

    private fun refreshLastRun() {
        val r = prefs.lastRun
        if (r == null) {
            binding.tvLastRun.text = "No runs yet"
            binding.tvLastRun.setTextColor(0xFF9E9E9E.toInt())
            return
        }
        val fmt = java.text.SimpleDateFormat("EEE HH:mm", java.util.Locale.getDefault())
        val tag = if (r.changed) " ✓ changed" else ""
        binding.tvLastRun.text = "Last run (${r.source}) ${fmt.format(java.util.Date(r.timestamp))}: ${r.message}$tag"
        binding.tvLastRun.setTextColor(
            when {
                !r.ok -> 0xFFC62828.toInt()      // red on error
                r.changed -> 0xFF2E7D32.toInt()  // green when values changed
                else -> 0xFF9E9E9E.toInt()       // grey for no-op
            }
        )
    }

    private fun refreshNextAlarm() {
        val info = getSystemService(AlarmManager::class.java).nextAlarmClock
        binding.tvNextAlarm.text = if (info == null) {
            "Next phone alarm: none set"
        } else {
            val fmt = java.text.SimpleDateFormat("EEE d MMM HH:mm", java.util.Locale.getDefault())
            "Next phone alarm: ${fmt.format(java.util.Date(info.triggerTime))}"
        }
    }

    private fun restoreUi() {
        binding.etLead.setText(prefs.leadMinutes.toString())
        binding.etOffset.setText(prefs.motionOffset.toString())
        binding.tvWake.text = prefs.wakeName ?: "(none)"
        binding.tvMotion.text = prefs.motionName ?: "(none)"
        binding.tvCaptureTime.text = "%02d:%02d".format(prefs.captureHour, prefs.captureMinute)
        binding.tvMotionOnTime.text = "%02d:%02d".format(prefs.motionOnHour, prefs.motionOnMinute)
        bindingSwitches = true
        binding.swEnable.isChecked = prefs.enabled
        binding.swMotionOn.isChecked = prefs.motionOnEnabled
        bindingSwitches = false
    }


    private fun pickAutomation(forMotion: Boolean) {
        val ip = prefs.bridgeIp
        val key = prefs.appKey
        if (ip == null || key == null) { status("Authenticate first"); return }
        status("Loading automations…")
        Thread {
            try {
                val items = fetchAutomations(ip, key, motionOnly = forMotion)
                runOnUiThread {
                    status("")
                    if (items.isEmpty()) {
                        status(if (forMotion) "No motion automations found" else "No automations found")
                        return@runOnUiThread
                    }
                    AlertDialog.Builder(this)
                        .setTitle(if (forMotion) "Pick motion automation" else "Pick wake-up automation")
                        .setItems(items.map { it.second }.toTypedArray()) { _, which ->
                            val (id, name) = items[which]
                            if (forMotion) {
                                prefs.motionId = id; prefs.motionName = name
                                binding.tvMotion.text = name
                            } else {
                                prefs.wakeId = id; prefs.wakeName = name
                                binding.tvWake.text = name
                            }
                            status("Selected: $name")
                        }
                        .show()
                }
            } catch (e: Exception) {
                runOnUiThread { status("Failed to load automations: ${e.message}") }
            }
        }.start()
    }

    private fun fetchAutomations(ip: String, key: String, motionOnly: Boolean): List<Pair<String, String>> {
        val client = HueClient(ip, key, prefs)
        val data = (json.parseToJsonElement(client.listAutomations()) as JsonObject)["data"]
            ?.jsonArray ?: return emptyList()
        return data.map { it as JsonObject }
            // Motion automations are the ones whose configuration has a "motion" block.
            .filter { !motionOnly || (it["configuration"] as? JsonObject)?.containsKey("motion") == true }
            .map { obj ->
                val id = obj["id"]!!.jsonPrimitive.content
                val name = obj["metadata"]?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "(unnamed)"
                id to name
            }
    }

    private fun pickCaptureTime() {
        TimePickerDialog(this, { _, h, m ->
            prefs.captureHour = h; prefs.captureMinute = m
            binding.tvCaptureTime.text = "%02d:%02d".format(h, m)
            // Re-arm at the new time if the daily sync is already on.
            if (prefs.enabled) {
                AlarmScheduler.scheduleCapture(this)
                status("Re-armed daily sync for %02d:%02d".format(h, m))
            }
        }, prefs.captureHour, prefs.captureMinute, true).show()
    }

    private fun pickMotionOnTime() {
        TimePickerDialog(this, { _, h, m ->
            prefs.motionOnHour = h; prefs.motionOnMinute = m
            binding.tvMotionOnTime.text = "%02d:%02d".format(h, m)
            if (prefs.motionOnEnabled) {
                AlarmScheduler.scheduleMotionOn(this)
                status("Re-armed motion-on for %02d:%02d".format(h, m))
            }
        }, prefs.motionOnHour, prefs.motionOnMinute, true).show()
    }

    private fun persistTimingFields() {
        binding.etLead.text.toString().toIntOrNull()?.let { prefs.leadMinutes = it }
        binding.etOffset.text.toString().toIntOrNull()?.let { prefs.motionOffset = it }
    }

    private fun onSyncSwitch(on: Boolean) {
        if (!on) {
            AlarmScheduler.cancelCapture(this)
            prefs.enabled = false
            status("Daily sync disabled")
            return
        }
        persistTimingFields()
        if (!requireExactAlarm()) { revertSwitch(binding.swEnable, false); return }
        AlarmScheduler.scheduleCapture(this)
        prefs.enabled = true
        status("Daily sync enabled for %02d:%02d".format(prefs.captureHour, prefs.captureMinute))
    }

    private fun onMotionOnSwitch(on: Boolean) {
        if (!on) {
            AlarmScheduler.cancelMotionOn(this)
            prefs.motionOnEnabled = false
            status("Motion-on disabled")
            return
        }
        if (prefs.motionId == null) {
            status("Pick a motion automation first"); revertSwitch(binding.swMotionOn, false); return
        }
        if (!requireExactAlarm()) { revertSwitch(binding.swMotionOn, false); return }
        AlarmScheduler.scheduleMotionOn(this)
        prefs.motionOnEnabled = true
        status("Motion-on enabled for %02d:%02d".format(prefs.motionOnHour, prefs.motionOnMinute))
    }

    private fun revertSwitch(sw: com.google.android.material.materialswitch.MaterialSwitch, value: Boolean) {
        bindingSwitches = true
        sw.isChecked = value
        bindingSwitches = false
    }

    /** Ensures exact-alarm permission; if missing, opens the settings screen and returns false. */
    private fun requireExactAlarm(): Boolean {
        if (AlarmScheduler.canScheduleExact(this)) return true
        status("Grant 'Alarms & reminders', then tap again")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startActivity(android.content.Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
        }
        return false
    }

    private fun syncNow() {
        persistTimingFields()
        val nextAlarm = getSystemService(AlarmManager::class.java).nextAlarmClock
        val nextCapture = AlarmScheduler.nextCaptureTime(this)
        // If the next alarm fires before the next scheduled capture, syncing now would reconfigure
        // the wake-up/motion automations around an imminent (possibly unintended) alarm — confirm first.
        if (nextAlarm != null && nextAlarm.triggerTime < nextCapture) {
            confirmSyncNow(nextAlarm.triggerTime, nextCapture)
        } else {
            runSync()
        }
    }

    private fun confirmSyncNow(alarmTime: Long, captureTime: Long) {
        val alarmFmt = java.text.SimpleDateFormat("EEE d MMM HH:mm", java.util.Locale.getDefault())
        val captureFmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        AlertDialog.Builder(this)
            .setTitle("Alarm before next capture")
            .setMessage(
                "Your next alarm (${alarmFmt.format(java.util.Date(alarmTime))}) is before the next " +
                    "capture (${captureFmt.format(java.util.Date(captureTime))}). Syncing now will set the " +
                    "wake-up and motion automations to this alarm. Continue?"
            )
            .setPositiveButton("Continue") { _, _ -> runSync() }
            .setNegativeButton("Cancel") { _, _ -> status("Sync cancelled") }
            .show()
    }

    private fun runSync() {
        status("Syncing…")
        Thread {
            val result = SyncLogic.run(applicationContext, "On-demand")
            runOnUiThread {
                status(result.message)
                refreshLastRun()
            }
        }.start()
    }

    private fun status(text: String) {
        binding.tvStatus.text = text
    }
}
