package com.example.huealarm

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.huealarm.databinding.ActivityBridgeBinding
import hue.HueClient

/** Separate screen for bridge IP entry + link-button authentication. */
class BridgeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBridgeBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBridgeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        binding.etBridgeIp.setText(prefs.bridgeIp ?: "")
        binding.tvAuthStatus.text = if (prefs.appKey != null) "Authenticated" else "Not authenticated"

        binding.btnSaveIp.setOnClickListener {
            prefs.bridgeIp = binding.etBridgeIp.text.toString().trim()
            status("Saved bridge IP: ${prefs.bridgeIp}")
        }
        binding.btnAuth.setOnClickListener { authenticate() }
    }

    private fun authenticate() {
        val ip = binding.etBridgeIp.text.toString().trim().ifBlank { prefs.bridgeIp }
        if (ip.isNullOrBlank()) { status("Set the bridge IP first"); return }
        prefs.bridgeIp = ip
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

    private fun status(text: String) {
        binding.tvStatus.text = text
    }
}
