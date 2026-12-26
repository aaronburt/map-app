package uk.co.aaronburt.mapapp.people

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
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
            )
        }
        return Household((root["home"] as? JsonObject)?.location(), people, stale = true)
    }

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
