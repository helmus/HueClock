package hue

import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.util.Base64
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

/**
 * Configures an OkHttp client to trust the Hue bridge's self-signed certificate via
 * trust-on-first-use (TOFU) pinning.
 *
 * The bridge's cert CN is the bridge id, not the IP we dial, so default verification fails.
 * On the first connection (no stored pin) we accept the presented leaf cert and record its
 * SHA-256; afterwards we require the leaf cert to match that pin. The hostname check is relaxed
 * only for the configured bridge IP.
 */
object HueTls {
    fun configure(
        builder: OkHttpClient.Builder,
        bridgeIp: String,
        pinStore: CertPinStore,
    ): OkHttpClient.Builder {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}

            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
                val leaf = chain?.firstOrNull()
                    ?: throw java.security.cert.CertificateException("No certificate presented")
                val fingerprint = sha256(leaf)
                val pinned = pinStore.loadPin()
                if (pinned == null) {
                    pinStore.savePin(fingerprint) // trust on first use
                } else if (pinned != fingerprint) {
                    throw java.security.cert.CertificateException(
                        "Bridge certificate does not match the pinned fingerprint"
                    )
                }
            }

            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }

        val sslContext = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(trustManager), null)
        }

        return builder
            .sslSocketFactory(sslContext.socketFactory, trustManager)
            .hostnameVerifier { hostname, _ -> hostname == bridgeIp }
    }

    private fun sha256(cert: X509Certificate): String =
        Base64.getEncoder().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        )
}
