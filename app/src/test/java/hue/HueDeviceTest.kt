package hue

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Ad-hoc runner for the CLIP v2 device listing. Requires app.key in hue.properties
 * (run HueAuthTest first):
 *   ./gradlew :app:testDebugUnitTest --tests "hue.HueDeviceTest"
 */
class HueDeviceTest {
    private val pretty = Json { prettyPrint = true }

    @Test
    fun listDevices() {
        val appKey = TestEnv.appKey
        assumeTrue("No app.key in hue.properties — run HueAuthTest first", appKey != null)

        val devices = HueClient(TestEnv.bridgeIp, appKey, TestEnv.pinStore).listDevices()

        assertNotNull(devices)
        println(pretty.encodeToString(JsonElement.serializer(), Json.parseToJsonElement(devices)))
    }
}
