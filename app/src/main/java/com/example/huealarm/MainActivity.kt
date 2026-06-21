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

        binding.btnSaveIp.setOnClickListener {
            prefs.bridgeIp = binding.etBridgeIp.text.toString().trim()
            status("Saved bridge IP: ${prefs.bridgeIp}")
        }
        binding.btnAuth.setOnClickListener { authenticate() }
        binding.btnPickWake.setOnClickListener { pickAutomation(forMotion = false) }
        binding.btnPickMotion.setOnClickListener { pickAutomation(forMotion = true) }
        binding.btnCaptureTime.setOnClickListener { pickCaptureTime() }
        binding.btnEnable.setOnClickListener { toggleEnable() }
        binding.btnSyncNow.setOnClickListener { syncNow() }

        refreshNextAlarm()
    }

    override fun onResume() {
        super.onResume()
        refreshNextAlarm()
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
        binding.etBridgeIp.setText(prefs.bridgeIp ?: "")
        binding.etLead.setText(prefs.leadMinutes.toString())
        binding.etOffset.setText(prefs.motionOffset.toString())
        binding.tvAuthStatus.text = if (prefs.appKey != null) "Authenticated" else "Not authenticated"
        binding.tvWake.text = "Wake-up: ${prefs.wakeName ?: "(none)"}"
        binding.tvMotion.text = "Motion: ${prefs.motionName ?: "(none)"}"
        binding.tvCaptureTime.text = "Capture at: %02d:%02d".format(prefs.captureHour, prefs.captureMinute)
        updateEnableButton()
    }

    private fun authenticate() {
        val ip = prefs.bridgeIp
        if (ip.isNullOrBlank()) { status("Set the bridge IP first"); return }
        status("Press the bridge link button now — waiting up to 30s…")
        Thread {
            try {
                val creds = HueClient(ip, null, prefs).authenticate { msg -> runOnUiThread { status(msg) } }
                prefs.appKey = creds.appKey
                prefs.clientKey = creds.clientKey
                runOnUiThread {
                    binding.tvAuthStatus.text = "Authenticated"
                    status("Authenticated and certificate pinned.")
                }
            } catch (e: Exception) {
                runOnUiThread { status("Auth failed: ${e.message}") }
            }
        }.start()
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
                AlarmScheduler.schedule(this)
                status("Re-armed daily sync for %02d:%02d".format(h, m))
            }
        }, prefs.captureHour, prefs.captureMinute, true).show()
    }

    private fun persistTimingFields() {
        binding.etLead.text.toString().toIntOrNull()?.let { prefs.leadMinutes = it }
        binding.etOffset.text.toString().toIntOrNull()?.let { prefs.motionOffset = it }
    }

    private fun toggleEnable() {
        if (prefs.enabled) {
            AlarmScheduler.cancel(this)
            prefs.enabled = false
            updateEnableButton()
            status("Daily sync disabled")
            return
        }
        persistTimingFields()
        if (!AlarmScheduler.canScheduleExact(this)) {
            status("Grant 'Alarms & reminders', then tap Enable again")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                startActivity(android.content.Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
            return
        }
        AlarmScheduler.schedule(this)
        prefs.enabled = true
        updateEnableButton()
        status("Daily sync enabled for %02d:%02d".format(prefs.captureHour, prefs.captureMinute))
    }

    private fun updateEnableButton() {
        binding.btnEnable.text = if (prefs.enabled) "Disable daily sync" else "Enable daily sync"
    }

    private fun syncNow() {
        persistTimingFields()
        status("Syncing…")
        Thread {
            val result = try {
                SyncLogic.run(applicationContext)
            } catch (e: Exception) {
                "error: ${e.message}"
            }
            runOnUiThread { status(result) }
        }.start()
    }

    private fun status(text: String) {
        binding.tvStatus.text = text
    }
}
