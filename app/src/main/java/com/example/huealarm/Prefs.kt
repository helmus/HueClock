package com.example.huealarm

import android.content.Context
import hue.CertPinStore

/** SharedPreferences-backed settings + the Android implementation of [CertPinStore]. */
class Prefs(context: Context) : CertPinStore {
    private val sp = context.getSharedPreferences("hue_alarm", Context.MODE_PRIVATE)

    var bridgeIp: String?
        get() = sp.getString("bridge_ip", null)
        set(v) = sp.edit().putString("bridge_ip", v).apply()

    var appKey: String?
        get() = sp.getString("app_key", null)
        set(v) = sp.edit().putString("app_key", v).apply()

    var clientKey: String?
        get() = sp.getString("client_key", null)
        set(v) = sp.edit().putString("client_key", v).apply()

    var wakeId: String?
        get() = sp.getString("wake_id", null)
        set(v) = sp.edit().putString("wake_id", v).apply()

    var wakeName: String?
        get() = sp.getString("wake_name", null)
        set(v) = sp.edit().putString("wake_name", v).apply()

    var motionId: String?
        get() = sp.getString("motion_id", null)
        set(v) = sp.edit().putString("motion_id", v).apply()

    var motionName: String?
        get() = sp.getString("motion_name", null)
        set(v) = sp.edit().putString("motion_name", v).apply()

    var captureHour: Int
        get() = sp.getInt("capture_hour", 3)
        set(v) = sp.edit().putInt("capture_hour", v).apply()

    var captureMinute: Int
        get() = sp.getInt("capture_minute", 0)
        set(v) = sp.edit().putInt("capture_minute", v).apply()

    var leadMinutes: Int
        get() = sp.getInt("lead_minutes", 30)
        set(v) = sp.edit().putInt("lead_minutes", v).apply()

    var motionOffset: Int
        get() = sp.getInt("motion_offset", 30)
        set(v) = sp.edit().putInt("motion_offset", v).apply()

    /** Whether the daily capture alarm is currently armed. */
    var enabled: Boolean
        get() = sp.getBoolean("sync_enabled", false)
        set(v) = sp.edit().putBoolean("sync_enabled", v).apply()

    /** Whether the daily "turn motion on" alarm is armed. */
    var motionOnEnabled: Boolean
        get() = sp.getBoolean("motion_on_enabled", false)
        set(v) = sp.edit().putBoolean("motion_on_enabled", v).apply()

    var motionOnHour: Int
        get() = sp.getInt("motion_on_hour", 10)
        set(v) = sp.edit().putInt("motion_on_hour", v).apply()

    var motionOnMinute: Int
        get() = sp.getInt("motion_on_minute", 0)
        set(v) = sp.edit().putInt("motion_on_minute", v).apply()

    /** Last sync run (scheduled or on-demand), for the top log line. */
    fun saveLastRun(r: SyncResult) {
        sp.edit()
            .putLong("last_run_time", r.timestamp)
            .putString("last_run_source", r.source)
            .putString("last_run_message", r.message)
            .putBoolean("last_run_changed", r.changed)
            .putBoolean("last_run_ok", r.ok)
            .apply()
    }

    val lastRun: SyncResult?
        get() {
            val t = sp.getLong("last_run_time", 0L)
            if (t == 0L) return null
            return SyncResult(
                t,
                sp.getString("last_run_source", "") ?: "",
                sp.getString("last_run_message", "") ?: "",
                sp.getBoolean("last_run_changed", false),
                sp.getBoolean("last_run_ok", true),
            )
        }

    // CertPinStore (trust-on-first-use)
    override fun loadPin(): String? = sp.getString("cert_pin", null)
    override fun savePin(sha256Base64: String) {
        sp.edit().putString("cert_pin", sha256Base64).apply()
    }
}
