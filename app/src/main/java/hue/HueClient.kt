package hue

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** One entry of a v1 API response array: either a `success` or an `error`. */
@Serializable
data class HueV1Entry(
    val success: HueV1Success? = null,
    val error: HueV1Error? = null,
)

@Serializable
data class HueV1Success(
    val username: String? = null,
    val clientkey: String? = null,
)

@Serializable
data class HueV1Error(
    val type: Int,
    val description: String = "",
)

data class Credentials(val appKey: String, val clientKey: String?)

/**
 * Minimal, platform-neutral Hue bridge client.
 *
 * @param bridgeIp local IP of the bridge (entered by the user / read from storage)
 * @param appKey   application key for authenticated CLIP v2 calls; null during initial auth
 * @param pinStore TOFU certificate-pin storage (file on JVM, SharedPreferences on Android)
 * @param mode     transport mode; LOCAL only for now
 */
class HueClient(
    private val bridgeIp: String,
    appKey: String? = null,
    pinStore: CertPinStore,
    private val mode: Mode = Mode.LOCAL,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .let { HueTls.configure(it, bridgeIp, pinStore) }
        .addInterceptor(HueModeInterceptor(mode, appKey))
        .build()

    /**
     * Authenticates against the v1 `/api` endpoint. The bridge's physical link button must be
     * pressed first; until it is, the bridge returns error 101 and we poll. Returns the
     * credentials on success — persistence is the caller's responsibility.
     *
     * @param log invoked with progress messages (e.g. "press the link button").
     */
    fun authenticate(
        attempts: Int = 15,
        intervalMillis: Long = 2000,
        log: (String) -> Unit = {},
    ): Credentials {
        val mediaType = "application/json".toMediaType()
        val payload = """{"devicetype":"${HueConfig.DEVICE_TYPE}","generateclientkey":true}"""

        repeat(attempts) { attempt ->
            val request = Request.Builder()
                .url("https://$bridgeIp/api")
                .post(payload.toRequestBody(mediaType))
                .build()

            val body = client.newCall(request).execute().use { it.body?.string().orEmpty() }
            val entry = json.decodeFromString<List<HueV1Entry>>(body).firstOrNull()

            val username = entry?.success?.username
            if (username != null) return Credentials(username, entry.success.clientkey)

            val err = entry?.error
            when {
                err?.type == 101 -> {
                    log("[${attempt + 1}/$attempts] Press the link button on the bridge… (${err.description})")
                    Thread.sleep(intervalMillis)
                }
                err != null -> error("Bridge returned error ${err.type}: ${err.description}")
                else -> error("Unexpected bridge response: $body")
            }
        }
        error("Timed out waiting for link button press after $attempts attempts.")
    }

    /** Reads the device list from the CLIP v2 API. Requires a valid app key. */
    fun listDevices(): String = getResource("device")

    /** Reads the configured automations (behavior_instance) from the CLIP v2 API. */
    fun listAutomations(): String = getResource("behavior_instance")

    /** Reads every resource on the bridge (used to resolve rids -> names). */
    fun listAllResources(): String = getResource()

    /**
     * GETs a CLIP v2 resource by type, e.g. "device", "behavior_instance",
     * "behavior_instance/{id}". With no type it returns every resource. Requires a valid app
     * key. Returns the raw JSON body.
     */
    fun getResource(type: String = ""): String {
        val suffix = if (type.isEmpty()) "" else "/$type"
        val request = Request.Builder()
            .url("https://$bridgeIp/clip/v2/resource$suffix")
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { "GET $type failed: HTTP ${resp.code} — $body" }
            return body
        }
    }

    /** PUTs a JSON body to a CLIP v2 resource, e.g. "behavior_instance/{id}". */
    fun putResource(type: String, jsonBody: String): String {
        val request = Request.Builder()
            .url("https://$bridgeIp/clip/v2/resource/$type")
            .put(jsonBody.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            check(resp.isSuccessful) { "PUT $type failed: HTTP ${resp.code} — $body" }
            // CLIP v2 returns HTTP 200 with a non-empty `errors` array for logical failures.
            val errors = (json.parseToJsonElement(body) as? JsonObject)?.get("errors")?.jsonArray
            if (!errors.isNullOrEmpty()) {
                val msg = errors.joinToString {
                    (it as? JsonObject)?.get("description")?.let { d -> (d as? JsonPrimitive)?.contentOrNull }
                        ?: it.toString()
                }
                error("PUT $type rejected by bridge: $msg")
            }
            return body
        }
    }

    /**
     * Sets an {hour, minute} time nested somewhere in a behavior_instance's configuration,
     * via read-modify-write (GET → replace only the leaf time → PUT the whole configuration).
     * [path] addresses the leaf "time" object: String = object key, Int = array index.
     */
    fun setBehaviorTimeAt(id: String, path: List<Any>, hour: Int, minute: Int): String {
        val instance = json.parseToJsonElement(getResource("behavior_instance/$id")) as JsonObject
        val data = instance["data"]?.jsonArray ?: error("malformed response for $id")
        require(data.isNotEmpty()) { "behavior_instance $id not found" }
        val config = (data[0] as JsonObject)["configuration"]
            ?: error("behavior_instance $id has no configuration")

        val newConfig = setAtPath(config, path, buildJsonObject {
            put("hour", hour)
            put("minute", minute)
        })
        val body = buildJsonObject {
            put("type", "behavior_instance")
            put("configuration", newConfig)
        }
        return putResource("behavior_instance/$id", body.toString())
    }

    /** Sets a "Basic wake up routine" instance's scheduled time. */
    fun setWakeUpTime(id: String, hour: Int, minute: Int): String =
        setBehaviorTimeAt(id, WAKE_UP_TIME_PATH, hour, minute)

    /** Sets the start time of a motion-sensor automation's nth timeslot (0-based). */
    fun setMotionSlotTime(id: String, slot: Int, hour: Int, minute: Int): String =
        setBehaviorTimeAt(id, motionSlotTimePath(slot), hour, minute)

    /** Enables or disables a behavior_instance (the automation's on/off flag). */
    fun setBehaviorEnabled(id: String, enabled: Boolean): String {
        val body = buildJsonObject {
            put("type", "behavior_instance")
            put("enabled", enabled)
        }
        return putResource("behavior_instance/$id", body.toString())
    }

    /**
     * Enables/disables an "area" motion automation. These instances reject
     * `behavior_instance.enabled` ("The instance doesn't support triggers."); the real flag
     * lives on the motion_area_configuration referenced by configuration.source.
     */
    fun setMotionAreaEnabled(behaviorInstanceId: String, enabled: Boolean): String {
        val instance = json.parseToJsonElement(getResource("behavior_instance/$behaviorInstanceId")) as JsonObject
        val data = instance["data"]?.jsonArray ?: error("malformed response for $behaviorInstanceId")
        require(data.isNotEmpty()) { "behavior_instance $behaviorInstanceId not found" }
        val source = ((data[0] as JsonObject)["configuration"] as? JsonObject)?.get("source") as? JsonObject
            ?: error("motion automation $behaviorInstanceId has no configuration.source")
        val rtype = (source["rtype"] as? JsonPrimitive)?.contentOrNull
        val rid = (source["rid"] as? JsonPrimitive)?.contentOrNull
            ?: error("motion automation source has no rid")
        require(rtype == "motion_area_configuration") {
            "unsupported motion source type '$rtype' — cannot toggle enabled"
        }
        val body = buildJsonObject {
            put("type", "motion_area_configuration")
            put("enabled", enabled)
        }
        return putResource("motion_area_configuration/$rid", body.toString())
    }

    // --- read helpers (used to detect whether a sync actually changed anything) ---

    private fun behaviorInstance(id: String): JsonObject? =
        ((json.parseToJsonElement(getResource("behavior_instance/$id")) as? JsonObject)
            ?.get("data")?.jsonArray?.firstOrNull()) as? JsonObject

    /** Current {hour,minute} at a config path within a behavior_instance, or null. */
    fun getBehaviorTimeAt(id: String, path: List<Any>): Pair<Int, Int>? {
        var cur: JsonElement = behaviorInstance(id)?.get("configuration") ?: return null
        for (k in path) {
            cur = when (k) {
                is String -> (cur as? JsonObject)?.get(k) ?: return null
                is Int -> (cur as? JsonArray)?.getOrNull(k) ?: return null
                else -> return null
            }
        }
        val o = cur as? JsonObject ?: return null
        val h = (o["hour"] as? JsonPrimitive)?.intOrNull ?: return null
        val m = (o["minute"] as? JsonPrimitive)?.intOrNull ?: return null
        return h to m
    }

    /** Whether a behavior_instance is enabled, or null. */
    fun isBehaviorEnabled(id: String): Boolean? =
        (behaviorInstance(id)?.get("enabled") as? JsonPrimitive)?.booleanOrNull

    /** Whether the area-motion automation behind a behavior_instance is enabled, or null. */
    fun isMotionAreaEnabled(behaviorInstanceId: String): Boolean? {
        val source = (behaviorInstance(behaviorInstanceId)?.get("configuration") as? JsonObject)
            ?.get("source") as? JsonObject ?: return null
        val rid = (source["rid"] as? JsonPrimitive)?.contentOrNull ?: return null
        val area = ((json.parseToJsonElement(getResource("motion_area_configuration/$rid")) as? JsonObject)
            ?.get("data")?.jsonArray?.firstOrNull()) as? JsonObject ?: return null
        return (area["enabled"] as? JsonPrimitive)?.booleanOrNull
    }

    private fun setAtPath(el: JsonElement, path: List<Any>, value: JsonElement): JsonElement {
        if (path.isEmpty()) return value
        return when (el) {
            is JsonObject -> {
                val key = path.first() as String
                val child = el[key] ?: error("path key '$key' not found")
                JsonObject(el.toMutableMap().also { it[key] = setAtPath(child, path.drop(1), value) })
            }
            is JsonArray -> {
                val idx = path.first() as Int
                JsonArray(el.toMutableList().also { it[idx] = setAtPath(el[idx], path.drop(1), value) })
            }
            else -> error("path extends beyond a leaf value")
        }
    }

    companion object {
        val WAKE_UP_TIME_PATH: List<Any> = listOf("when", "time_point", "time")
        fun motionSlotTimePath(slot: Int): List<Any> =
            listOf("motion", "when", "timeslots", slot, "start_time", "time")
    }
}
