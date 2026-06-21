package hue

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Switches outbound requests between LOCAL bridge access and (deferred) REMOTE cloud access.
 *
 * LOCAL: injects the `hue-application-key` header when an app key is available (the client
 * already targets the bridge IP directly).
 *
 * REMOTE: deferred — will route through api.meethue.com/route with an OAuth Bearer token.
 */
class HueModeInterceptor(
    private val mode: Mode,
    private val appKey: String? = null,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        val rewritten = when (mode) {
            Mode.LOCAL ->
                request.newBuilder()
                    .apply { if (appKey != null) header("hue-application-key", appKey) }
                    .build()

            Mode.REMOTE ->
                TODO("Remote/OAuth mode deferred: route via api.meethue.com with a Bearer token")
        }

        return chain.proceed(rewritten)
    }
}
