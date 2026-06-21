package hue

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlin.math.roundToInt

/**
 * Ad-hoc runner that lists the bridge's configured automations (behavior_instance) with the
 * relevant metadata for each (wake-up time, day schedule, scene/room used, durations…), with
 * rids resolved to human names. Requires app.key in hue.properties (run HueAuthTest first):
 *   ./gradlew test --tests "hue.HueAutomationTest" --rerun-tasks --console=plain
 *
 * Set HUE_RAW=1 to also dump the full JSON.
 *
 * Note: `enabled` means the automation is available/configured — NOT that it is currently
 * running. The bridge's runtime status is shown separately as `status`/`state`.
 */
class HueAutomationTest {
    private val pretty = Json { prettyPrint = true }

    @Test
    fun listAutomations() {
        val appKey = TestEnv.appKey
        assumeTrue("No app.key in hue.properties — run HueAuthTest first", appKey != null)

        val client = HueClient(TestEnv.bridgeIp, appKey, TestEnv.pinStore)
        val raw = client.listAutomations()
        assertNotNull(raw)

        // Resolve rids -> names from the full resource list (rooms, scenes, lights, scripts…).
        val names: Map<String, String> = try {
            buildNameIndex(client.listAllResources())
        } catch (e: Exception) {
            println("(name lookup failed, showing raw rids: ${e.message})\n")
            emptyMap()
        }

        val rows = ((Json.parseToJsonElement(raw) as JsonObject)["data"]?.jsonArray
            ?: JsonArray(emptyList())).map { it as JsonObject }

        if (rows.isEmpty()) {
            println("No automations configured on the bridge.")
            return
        }

        println("Found ${rows.size} automation(s):\n")
        rows.forEachIndexed { i, obj ->
            val title = obj.str("metadata", "name") ?: "(unnamed)"
            val enabled = obj["enabled"]?.let { (it as? JsonPrimitive)?.contentOrNull } ?: "?"
            val status = obj.str("status") ?: "-"
            val type = obj.str("script_id")?.let { names[it] ?: it.take(8) + "…" } ?: "-"
            val id = obj.str("id")?.take(8)?.plus("…") ?: "-"

            // `status` is the instance lifecycle, not whether a timer is actively counting.
            // Actual runtime activity lives in `state`.
            val state = obj["state"]

            println("  ${(i + 1).toString().padStart(2)}. $title")
            println("        enabled=$enabled  lifecycle=$status")
            println("        type=$type  id=$id")
            println("        state: ${state ?: "(none reported)"}")

            val cfg = obj["configuration"] as? JsonObject
            if (cfg != null) {
                summarize(cfg, names).forEach { println("        • $it") }
                println("        config: $cfg")
            }
            println()
        }

        if (System.getenv("HUE_RAW") == "1") {
            println("--- raw ---")
            println(pretty.encodeToString(JsonElement.serializer(), Json.parseToJsonElement(raw)))
        }
    }

    // ---- configuration summarizer (best-effort, shape varies per behavior_script) ----

    private fun summarize(cfg: JsonObject, names: Map<String, String>): List<String> {
        val out = mutableListOf<String>()

        // Scheduled time + recurrence (wake-up, go-to-sleep…).
        (cfg["when"] as? JsonObject)?.let { w ->
            timeStr(w)?.let { out += "at $it" }
            (w["recurrence_days"] as? JsonArray)?.let { out += "on ${days(it)}" }
        }
        cfg["fade_in_duration"].seconds()?.let { out += "fade-in ${duration(it)}" }
        cfg["duration"].seconds()?.let { out += "duration ${duration(it)}" }
        (cfg["end_brightness"] as? JsonPrimitive)?.doubleOrNull?.let { out += "end brightness ${it.roundToInt()}%" }
        (cfg["style"] as? JsonPrimitive)?.contentOrNull?.let { out += "style $it" }
        (cfg["when_constrained"] as? JsonObject)?.str("type")?.let { out += "only when $it" }

        // what[] -> recall a recipe/scene in a room.
        (cfg["what"] as? JsonArray)?.forEach { item ->
            val o = item as? JsonObject ?: return@forEach
            val room = ref((o["group"] as? JsonObject)?.str("rid"), names)
            val recall = o["recall"] as? JsonObject
            if (recall != null) {
                val what = ref(recall.str("rid"), names)
                val kind = recall.str("rtype") ?: "recall"
                out += "recall $kind “$what” in $room"
            }
        }

        // Motion sensor timeslots.
        (cfg["motion"] as? JsonObject)?.let { motion ->
            ((motion["when"] as? JsonObject)?.get("timeslots") as? JsonArray)?.forEach { slot ->
                val s = slot as? JsonObject ?: return@forEach
                val from = timeStr(s["start_time"]) ?: "?"
                val onMotion = recallName(s["on_motion"], names)?.let { "→ $it" } ?: "→ (no change)"
                val offMin = ((s["on_no_motion"] as? JsonObject)?.get("after") as? JsonObject)
                    ?.get("minutes")?.let { (it as? JsonPrimitive)?.intOrNull }
                val off = offMin?.let { ", off after ${it}m" } ?: ""
                out += "from $from: $onMotion$off"
            }
        }

        // Affected rooms, when not already implied by what/motion lines.
        if (cfg["what"] == null) {
            val rooms = (cfg["where"] as? JsonArray)?.mapNotNull {
                ref(((it as? JsonObject)?.get("group") as? JsonObject)?.str("rid"), names)
            }?.distinct().orEmpty()
            if (rooms.isNotEmpty()) out += "in ${rooms.joinToString(", ")}"
        }

        return out
    }

    /** Build rid -> display name from a full /clip/v2/resource dump. */
    private fun buildNameIndex(allResources: String): Map<String, String> {
        val data = (Json.parseToJsonElement(allResources) as JsonObject)["data"]?.jsonArray
            ?: return emptyMap()
        val map = HashMap<String, String>()
        for (e in data) {
            val o = e as? JsonObject ?: continue
            val id = o.str("id") ?: continue
            (o.str("metadata", "name") ?: o.str("metadata", "archetype"))?.let { map[id] = it }
        }
        return map
    }

    private fun ref(rid: String?, names: Map<String, String>): String =
        if (rid == null) "?" else names[rid] ?: "⟨${rid.take(8)}⟩"

    /** First {hour,minute} found anywhere under [el], formatted HH:MM. */
    private fun timeStr(el: JsonElement?): String? {
        when (el) {
            is JsonObject -> {
                val h = el["hour"]?.let { (it as? JsonPrimitive)?.intOrNull }
                val m = el["minute"]?.let { (it as? JsonPrimitive)?.intOrNull }
                if (h != null && m != null) return "%02d:%02d".format(h, m)
                el.values.forEach { timeStr(it)?.let { r -> return r } }
            }
            is JsonArray -> el.forEach { timeStr(it)?.let { r -> return r } }
            else -> {}
        }
        return null
    }

    /** First recall rid found anywhere under [el], resolved to a name. */
    private fun recallName(el: JsonElement?, names: Map<String, String>): String? {
        fun find(e: JsonElement?): String? {
            when (e) {
                is JsonObject -> {
                    (e["recall"] as? JsonObject)?.str("rid")?.let { return it }
                    e.values.forEach { find(it)?.let { r -> return r } }
                }
                is JsonArray -> e.forEach { find(it)?.let { r -> return r } }
                else -> {}
            }
            return null
        }
        return find(el)?.let { ref(it, names) }
    }

    private fun JsonElement?.seconds(): Int? =
        (this as? JsonObject)?.get("seconds")?.let { (it as? JsonPrimitive)?.intOrNull }

    private fun duration(totalSeconds: Int): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return when {
            m == 0 -> "${s}s"
            s == 0 -> "${m}m"
            else -> "${m}m${s}s"
        }
    }

    private fun days(arr: JsonArray): String {
        val set = arr.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.lowercase() }.toSet()
        val weekdays = setOf("monday", "tuesday", "wednesday", "thursday", "friday")
        val weekend = setOf("saturday", "sunday")
        return when {
            set == weekdays -> "weekdays"
            set == weekend -> "weekends"
            set == weekdays + weekend -> "every day"
            else -> set.joinToString(",") { it.replaceFirstChar(Char::uppercase).take(3) }
        }
    }

    /** Safe nested string lookup, e.g. str("metadata", "name"). */
    private fun JsonObject.str(vararg path: String): String? {
        var cur: JsonElement? = this
        for (key in path) cur = (cur as? JsonObject)?.get(key)
        return (cur as? JsonPrimitive)?.contentOrNull
    }
}
