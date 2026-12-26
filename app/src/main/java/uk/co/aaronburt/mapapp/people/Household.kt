package uk.co.aaronburt.mapapp.people

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

private const val EARTH_RADIUS = 6_371_008.8

const val HOME_ZONE = "zone.home"

data class Location(val latitude: Double, val longitude: Double) {
    fun metresTo(other: Location): Double {
        val from = Math.toRadians(latitude)
        val to = Math.toRadians(other.latitude)
        val across = sin((to - from) / 2).pow(2) +
            cos(from) * cos(to) * sin(Math.toRadians(other.longitude - longitude) / 2).pow(2)
        return 2 * EARTH_RADIUS * asin(sqrt(across.coerceIn(0.0, 1.0)))
    }
}

data class Person(
    val id: String,
    val name: String,
    val state: String,
    val location: Location?,
    val updated: Long,
    val picture: String? = null,
) {
    val initial: String = name.trim().let { if (it.isEmpty()) "?" else String(Character.toChars(it.codePointAt(0))).uppercase() }
    val isHome: Boolean get() = state == "home"
}

data class Household(
    val home: Location?,
    val people: List<Person>,
    val hidden: Set<String> = emptySet(),
    val stale: Boolean = false,
) {
    val visible: List<Person> get() = people.filterNot { it.id in hidden }
}

class Entities {
    private class Entity(val state: String, val attributes: Map<String, JsonElement>, val updated: Double)

    private val entities = mutableMapOf<String, Entity>()

    fun apply(event: JsonObject) {
        event["a"]?.jsonObject?.forEach { (id, value) ->
            val state = value.jsonObject
            entities[id] = Entity(state.text("s").orEmpty(), state.attributes(), state.updated() ?: 0.0)
        }
        event["c"]?.jsonObject?.forEach { (id, value) ->
            val old = entities[id] ?: return@forEach
            val added = value.jsonObject["+"]?.jsonObject ?: JsonObject(emptyMap())
            val removed = value.jsonObject["-"]?.jsonObject?.get("a")?.jsonArray.orEmpty().map { it.jsonPrimitive.content }
            entities[id] = Entity(
                state = added.text("s") ?: old.state,
                attributes = old.attributes - removed.toSet() + added.attributes(),
                updated = added.updated() ?: old.updated,
            )
        }
        event["r"]?.jsonArray?.forEach { entities.remove(it.jsonPrimitive.content) }
    }

    fun household(): Household {
        val home = entities[HOME_ZONE]?.location()
        val people = entities.filterKeys(::isPerson).map { (id, entity) ->
            Person(
                id = id,
                name = entity.attributes["friendly_name"].text() ?: id.substringAfter('.'),
                state = entity.state,
                location = entity.location() ?: home.takeIf { entity.state == "home" },
                updated = (entity.updated * 1000).toLong(),
                picture = entity.attributes["entity_picture"].text()?.takeIf { it.isNotBlank() },
            )
        }
        return Household(home, people.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, Person::name).thenBy(Person::id)))
    }

    private fun Entity.location(): Location? {
        val latitude = (attributes["latitude"] as? JsonPrimitive)?.doubleOrNull ?: return null
        val longitude = (attributes["longitude"] as? JsonPrimitive)?.doubleOrNull ?: return null
        return Location(latitude, longitude).takeIf { latitude in -90.0..90.0 && longitude in -180.0..180.0 }
    }

    private fun JsonObject.attributes(): Map<String, JsonElement> = get("a")?.jsonObject.orEmpty()

    private fun JsonObject.updated(): Double? =
        (get("lu") as? JsonPrimitive)?.doubleOrNull ?: (get("lc") as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.text(name: String): String? = get(name).text()

    private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull

    companion object {
        fun isPerson(id: String) = id.startsWith("person.")
    }
}
