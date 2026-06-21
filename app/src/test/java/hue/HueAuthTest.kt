package hue

import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Ad-hoc runner for the v1 link-button auth flow.
 *
 * Press the link button on the bridge, then run:
 *   ./gradlew :app:testDebugUnitTest --tests "hue.HueAuthTest"
 */
class HueAuthTest {
    @Test
    fun authenticateAndSaveKey() {
        val ip = TestEnv.bridgeIp
        println("Make sure you have pressed the link button on the bridge at $ip.")

        val creds = HueClient(bridgeIp = ip, appKey = null, pinStore = TestEnv.pinStore)
            .authenticate(log = ::println)
        TestEnv.saveCredentials(ip, creds)

        assertFalse("Expected a non-blank app key", creds.appKey.isBlank())
        println("App key: ${creds.appKey}")
        println("Client key present: ${creds.clientKey != null}")
    }
}
