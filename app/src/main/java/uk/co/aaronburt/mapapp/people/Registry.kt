package uk.co.aaronburt.mapapp.people

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

object Registry {
    fun trackers(attributes: JsonObject?): List<String> =
        (listOfNotNull(attributes?.get("source").text()) + (attributes?.get("device_trackers") as? JsonArray).orEmpty().mapNotNull { it.text() })
            .filter { it.startsWith("device_tracker.") }
            .distinct()

    fun sensors(entries: JsonArray, trackers: Collection<String>): Map<String, Sensors> {
        val all = entries.filterIsInstance<JsonObject>()
        val devices = all.associate { it["entity_id"].text() to it["device_id"].text() }
        return trackers.mapNotNull { tracker ->
            val device = devices[tracker] ?: return@mapNotNull null
            val onDevice = all.filter { it["device_id"].text() == device }
            fun find(suffix: String) =
                onDevice.firstOrNull { it["unique_id"].text()?.endsWith(suffix) == true }?.get("entity_id").text()
            val found = Sensors(
                battery = find("_battery_level"),
                batteryState = find("_battery_state"),
                charging = find("_is_charging"),
                activity = find("_activity"),
                address = find("_geocoded_location"),
            )
            if (found == Sensors()) null else tracker to found
        }.toMap()
    }

    fun Sensors.all(): List<String> = listOfNotNull(battery, batteryState, charging, activity, address)

    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull
}
