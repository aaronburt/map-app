package uk.co.aaronburt.mapapp.people

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class Marker(val person: Person, val location: Location, val x: Double, val y: Double)

object Markers {
    const val HOME_ICON = "home"

    private const val TOGETHER = 40.0
    private const val SPACE = 52.0
    private const val HOME_GAP = 40.0
    private const val START = -41.0

    private val palette = listOf(
        "#9A5B00", "#00669E", "#B3265A", "#2E6B2F", "#5B4BB7", "#8A4B38", "#006A60", "#8A3FA0",
    )

    fun place(household: Household): List<Marker> {
        val groups = mutableListOf<Pair<Location, MutableList<Person>>>()
        household.home?.let { groups += it to mutableListOf() }
        household.visible.forEach { person ->
            val location = person.location ?: return@forEach
            val group = groups.firstOrNull { it.first.metresTo(location) <= TOGETHER }
            if (group == null) groups += location to mutableListOf(person) else group.second += person
        }
        return groups.flatMap { (anchor, people) ->
            val radius = when {
                anchor === household.home -> max(HOME_GAP, people.size * SPACE / (2 * PI))
                people.size == 1 -> 0.0
                else -> max(SPACE / 2, people.size * SPACE / (2 * PI))
            }
            people.mapIndexed { index, person ->
                val angle = Math.toRadians(START + index * 360.0 / people.size)
                Marker(person, anchor, radius * cos(angle), radius * sin(angle))
            }
        }
    }

    fun colors(household: Household): Map<String, String> =
        household.people.map { it.id }.sorted().withIndex().associate { (index, id) -> id to palette[index % palette.size] }

    fun icon(person: Person, selected: Boolean, offline: Boolean, pictured: Set<String> = emptySet()): String =
        listOfNotNull(
            person.id,
            person.initial,
            if (selected) "on" else "off",
            if (offline) "offline" else "online",
            person.picture?.takeIf { it in pictured },
        ).joinToString("|")

    fun geoJson(
        household: Household?,
        selected: String?,
        offline: Boolean,
        pictured: Set<String> = emptySet(),
    ): JsonObject = buildJsonObject {
        put("type", "FeatureCollection")
        putJsonArray("features") {
            household?.home?.let { home ->
                addJsonObject { feature(home, HOME_ICON, 0.0, 0.0, 0, null) }
            }
            household?.let(::place).orEmpty().forEachIndexed { index, marker ->
                val isSelected = marker.person.id == selected
                val order = if (isSelected) Int.MAX_VALUE else index + 1
                addJsonObject {
                    val icon = icon(marker.person, isSelected, offline, pictured)
                    feature(marker.location, icon, marker.x, marker.y, order, marker.person.id)
                }
            }
        }
    }

    private fun JsonObjectBuilder.feature(
        location: Location,
        icon: String,
        x: Double,
        y: Double,
        order: Int,
        person: String?,
    ) {
        put("type", "Feature")
        putJsonObject("geometry") {
            put("type", "Point")
            putJsonArray("coordinates") {
                add(location.longitude)
                add(location.latitude)
            }
        }
        putJsonObject("properties") {
            put("icon", icon)
            put("order", order)
            person?.let { put("person", it) }
            putJsonArray("offset") {
                add(x)
                add(y)
            }
        }
    }
}
