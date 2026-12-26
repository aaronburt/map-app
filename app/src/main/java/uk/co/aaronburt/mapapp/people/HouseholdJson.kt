package uk.co.aaronburt.mapapp.people

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

object HouseholdJson {
    fun encode(household: Household): String = buildJsonObject {
        household.home?.let { put("home", buildJsonObject { location(it) }) }
        put(
            "people",
            buildJsonArray {
                household.people.forEach { person ->
                    add(
                        buildJsonObject {
                            put("id", person.id)
                            put("name", person.name)
                            put("state", person.state)
                            put("updated", person.updated)
                            person.picture?.let { put("picture", it) }
                            extras(person.extras)
                            person.location?.let { location(it) }
                        },
                    )
                }
            },
        )
    }.toString()

    fun decode(text: String): Household? {
        val root = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        } ?: return null
        val people = (root["people"] as? JsonArray ?: return null).mapNotNull { element ->
            val person = element as? JsonObject ?: return@mapNotNull null
            Person(
                id = person["id"].text() ?: return@mapNotNull null,
                name = person["name"].text() ?: return@mapNotNull null,
                state = person["state"].text().orEmpty(),
                location = person.location(),
                updated = (person["updated"] as? JsonPrimitive)?.longOrNull ?: 0,
                picture = person["picture"].text(),
                extras = person.extras(),
            )
        }
        return Household((root["home"] as? JsonObject)?.location(), people, stale = true)
    }

    private fun JsonObjectBuilder.extras(extras: Extras) {
        extras.battery?.let { put("battery", it) }
        if (extras.charging) put("charging", true)
        extras.activity?.let { put("activity", it) }
        extras.speed?.let { put("speed", it) }
        extras.heading?.let { put("heading", it) }
        extras.accuracy?.let { put("accuracy", it) }
        extras.altitude?.let { put("altitude", it) }
        extras.address?.let { put("address", it) }
    }

    private fun JsonObject.extras() = Extras(
        battery = (get("battery") as? JsonPrimitive)?.intOrNull,
        charging = (get("charging") as? JsonPrimitive)?.booleanOrNull == true,
        activity = get("activity").text(),
        speed = number("speed"),
        heading = number("heading"),
        accuracy = number("accuracy"),
        altitude = number("altitude"),
        address = get("address").text(),
    )

    private fun JsonObject.number(name: String): Double? = (get(name) as? JsonPrimitive)?.doubleOrNull

    private fun JsonObjectBuilder.location(location: Location) {
        put("latitude", location.latitude)
        put("longitude", location.longitude)
    }

    private fun JsonObject.location(): Location? {
        val latitude = (get("latitude") as? JsonPrimitive)?.doubleOrNull ?: return null
        val longitude = (get("longitude") as? JsonPrimitive)?.doubleOrNull ?: return null
        return Location(latitude, longitude)
    }

    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull
}
