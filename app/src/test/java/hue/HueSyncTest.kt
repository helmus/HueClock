package hue

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Verifies the two-automation sync the Android app performs from one phone alarm:
 *   - wake-up time  = alarm − lead
 *   - Bedroom motion slot[0] = alarm + offset
 * Run: ./gradlew :app:testDebugUnitTest --tests "hue.HueSyncTest"
 */
class HueSyncTest {
    @Test
    fun syncBothAutomationsFromAlarm() {
        val appKey = TestEnv.appKey
        assumeTrue("No app.key in hue.properties — run HueAuthTest first", appKey != null)
        val client = HueClient(TestEnv.bridgeIp, appKey, TestEnv.pinStore)

        // Pretend the phone's next alarm is 07:00.
        val alarmH = 7; val alarmM = 0
        val leadMin = 0        // wake-up fade starts at alarm − lead
        val motionOffset = 30  // motion slot[0] = alarm + 30

        val instances = (Json.parseToJsonElement(client.listAutomations()) as JsonObject)["data"]!!
            .jsonArray.map { it as JsonObject }
        fun name(o: JsonObject) = o["metadata"]!!.jsonObject["name"]!!.jsonPrimitive.content
        fun id(o: JsonObject) = o["id"]!!.jsonPrimitive.content

        val wake = instances.first { name(it) == "Wake up" }
        val bedroom = instances.first {
            name(it) == "Bedroom" && (it["configuration"] as JsonObject).containsKey("motion")
        }

        val (wh, wm) = addMinutes(alarmH, alarmM, -leadMin)
        val (mh, mm) = addMinutes(alarmH, alarmM, motionOffset)

        client.setWakeUpTime(id(wake), wh, wm)
        client.setMotionSlotTime(id(bedroom), 0, mh, mm)

        val wakeNow = timeAt(readConfig(client, id(wake)), HueClient.WAKE_UP_TIME_PATH)
        val bedNow = timeAt(readConfig(client, id(bedroom)), HueClient.motionSlotTimePath(0))
        println("alarm %02d:%02d → wake-up %02d:%02d, bedroom slot0 %02d:%02d"
            .format(alarmH, alarmM, wakeNow.first, wakeNow.second, bedNow.first, bedNow.second))

        assertEquals("wake-up time not updated", wh to wm, wakeNow)
        assertEquals("bedroom slot[0] not updated", mh to mm, bedNow)
    }

    private fun readConfig(client: HueClient, id: String): JsonElement =
        ((Json.parseToJsonElement(client.getResource("behavior_instance/$id")) as JsonObject)
            ["data"]!!.jsonArray[0] as JsonObject)["configuration"]!!

    private fun timeAt(config: JsonElement, path: List<Any>): Pair<Int, Int> {
        var cur = config
        for (k in path) cur = when (k) {
            is String -> (cur as JsonObject)[k]!!
            is Int -> (cur as JsonArray)[k]
            else -> error("bad path element $k")
        }
        val o = cur as JsonObject
        return o["hour"]!!.jsonPrimitive.int to o["minute"]!!.jsonPrimitive.int
    }

    private fun addMinutes(h: Int, m: Int, delta: Int): Pair<Int, Int> {
        val t = (((h * 60 + m + delta) % 1440) + 1440) % 1440
        return t / 60 to t % 60
    }
}
