package hue

/** Static configuration shared by all platforms. */
object HueConfig {
    /** devicetype sent during v1 auth: "<app_name>#<instance_name>". */
    const val DEVICE_TYPE = "hue_proto#willem"
}

/** Transport mode. REMOTE (cloud OAuth) is deferred — see HueModeInterceptor. */
enum class Mode { LOCAL, REMOTE }

/**
 * Persists the trust-on-first-use certificate pin (base64 SHA-256 of the bridge's leaf cert).
 * Implemented per platform: a file on the JVM, SharedPreferences on Android.
 */
interface CertPinStore {
    fun loadPin(): String?
    fun savePin(sha256Base64: String)
}
