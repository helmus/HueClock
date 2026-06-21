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

    // CertPinStore (trust-on-first-use)
    override fun loadPin(): String? = sp.getString("cert_pin", null)
    override fun savePin(sha256Base64: String) {
        sp.edit().putString("cert_pin", sha256Base64).apply()
    }
}
