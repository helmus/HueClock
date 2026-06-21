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

        binding.btnBridgeSetup.setOnClickListener {
            startActivity(android.content.Intent(this, BridgeActivity::class.java))
        }
        binding.btnPickWake.setOnClickListener { pickAutomation(forMotion = false) }
        binding.btnPickMotion.setOnClickListener { pickAutomation(forMotion = true) }
        binding.btnCaptureTime.setOnClickListener { pickCaptureTime() }
        binding.btnEnable.setOnClickListener { toggleEnable() }
        binding.btnSyncNow.setOnClickListener { syncNow() }
        binding.btnMotionOnTime.setOnClickListener { pickMotionOnTime() }
        binding.btnMotionOnToggle.setOnClickListener { toggleMotionOn() }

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
        binding.tvWake.text = "Wake-up: ${prefs.wakeName ?: "(none)"}"
        binding.tvMotion.text = "Motion: ${prefs.motionName ?: "(none)"}"
        binding.tvCaptureTime.text = "Capture at: %02d:%02d".format(prefs.captureHour, prefs.captureMinute)
        binding.tvMotionOnTime.text = "Motion on at: %02d:%02d".format(prefs.motionOnHour, prefs.motionOnMinute)
        updateEnableButton()
        updateMotionOnButton()
    }


    private fun pickAutomation(forMotion: Boolean) {
        val ip = prefs.bridgeIp
        val key = prefs.appKey
        if (ip == null || key == null) { status("Authenticate first"); return }
        status("Loading automations…")
        Thread {
            try {
                val items = fetchAutomations(ip, key)
                runOnUiThread {
                    AlertDialog.Builder(this)
                        .setTitle(if (forMotion) "Pick motion automation" else "Pick wake-up automation")
                        .setItems(items.map { it.second }.toTypedArray()) { _, which ->
                            val (id, name) = items[which]
                            if (forMotion) {
                                prefs.motionId = id; prefs.motionName = name
                                binding.tvMotion.text = "Motion: $name"
                            } else {
                                prefs.wakeId = id; prefs.wakeName = name
                                binding.tvWake.text = "Wake-up: $name"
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

    private fun fetchAutomations(ip: String, key: String): List<Pair<String, String>> {
        val client = HueClient(ip, key, prefs)
        val data = (json.parseToJsonElement(client.listAutomations()) as JsonObject)["data"]
            ?.jsonArray ?: return emptyList()
        return data.map { it as JsonObject }.map { obj ->
            val id = obj["id"]!!.jsonPrimitive.content
            val name = obj["metadata"]?.jsonObject?.get("name")?.jsonPrimitive?.content ?: "(unnamed)"
            id to name
        }
    }

    private fun pickCaptureTime() {
        TimePickerDialog(this, { _, h, m ->
            prefs.captureHour = h; prefs.captureMinute = m
            binding.tvCaptureTime.text = "Capture at: %02d:%02d".format(h, m)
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
            binding.tvMotionOnTime.text = "Motion on at: %02d:%02d".format(h, m)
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

    private fun toggleEnable() {
        if (prefs.enabled) {
            AlarmScheduler.cancelCapture(this)
            prefs.enabled = false
            updateEnableButton()
            status("Daily sync disabled")
            return
        }
        persistTimingFields()
        if (!requireExactAlarm()) return
        AlarmScheduler.scheduleCapture(this)
        prefs.enabled = true
        updateEnableButton()
        status("Daily sync enabled for %02d:%02d".format(prefs.captureHour, prefs.captureMinute))
    }

    private fun updateEnableButton() {
        binding.btnEnable.text = if (prefs.enabled) "Disable daily sync" else "Enable daily sync"
    }

    private fun toggleMotionOn() {
        if (prefs.motionOnEnabled) {
            AlarmScheduler.cancelMotionOn(this)
            prefs.motionOnEnabled = false
            updateMotionOnButton()
            status("Motion-on disabled")
            return
        }
        if (prefs.motionId == null) { status("Pick a motion automation first"); return }
        if (!requireExactAlarm()) return
        AlarmScheduler.scheduleMotionOn(this)
        prefs.motionOnEnabled = true
        updateMotionOnButton()
        status("Motion-on enabled for %02d:%02d".format(prefs.motionOnHour, prefs.motionOnMinute))
    }

    private fun updateMotionOnButton() {
        binding.btnMotionOnToggle.text =
            if (prefs.motionOnEnabled) "Disable motion-on" else "Enable motion-on"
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
