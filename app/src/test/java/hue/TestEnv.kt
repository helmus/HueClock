package hue

import java.io.File
import java.util.Properties

/**
 * JVM-only test wiring: reads bridge IP / app key from hue.properties (repo root, the test
 * working dir) and provides a file-backed CertPinStore. The Android app uses SharedPreferences
 * instead — only this glue is per-platform.
 */
object TestEnv {
    private val propsFile = File("hue.properties")

    private fun props(): Properties = Properties().apply {
        if (propsFile.exists()) propsFile.bufferedReader().use { load(it) }
    }

    val bridgeIp: String
        get() = props().getProperty("bridge.ip") ?: error("bridge.ip missing in hue.properties")

    val appKey: String? get() = props().getProperty("app.key")

    val pinStore: CertPinStore = FilePinStore(File("hue.pin"))

    fun saveCredentials(bridgeIp: String, creds: Credentials) {
        val p = props()
        p.setProperty("bridge.ip", bridgeIp)
        p.setProperty("app.key", creds.appKey)
        creds.clientKey?.let { p.setProperty("client.key", it) }
        propsFile.bufferedWriter().use { p.store(it, "Hue bridge credentials") }
    }
}

class FilePinStore(private val file: File) : CertPinStore {
    override fun loadPin(): String? =
        if (file.exists()) file.readText().trim().ifEmpty { null } else null

    override fun savePin(sha256Base64: String) {
        file.writeText(sha256Base64)
    }
}
