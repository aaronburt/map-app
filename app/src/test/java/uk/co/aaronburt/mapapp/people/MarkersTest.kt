package uk.co.aaronburt.mapapp.people

import kotlin.math.hypot
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkersTest {
    private val home = Location(51.5, -0.1)
    private fun person(id: Int, location: Location?) = Person("person.$id", "P$id", "x", location, 0)

    @Test
    fun peopleTogetherNeverCoverEachOtherOrHome() {
        listOf(home, null).forEach { zone ->
            for (count in 2..12) {
                val markers = Markers.place(Household(zone, List(count) { person(it, home) }))
                assertEquals(count, markers.size)
                markers.forEachIndexed { index, a ->
                    if (zone != null) assertTrue(hypot(a.x, a.y) >= 39.9)
                    markers.drop(index + 1).forEach { b -> assertTrue("$count", hypot(a.x - b.x, a.y - b.y) >= 41.5) }
                }
            }
        }
    }

    @Test
    fun someoneAloneSitsOnTheirLocation() {
        val away = Location(51.6, -0.1)
        val markers = Markers.place(Household(home, listOf(person(1, away), person(2, null))))
        assertEquals(listOf("person.1" to away), markers.map { it.person.id to it.location })
        assertEquals(0.0, hypot(markers[0].x, markers[0].y), 0.0)
    }

    @Test
    fun selectedPersonIsDrawnLast() {
        val household = Household(home, listOf(person(1, home), person(2, home)))
        val features = Markers.geoJson(household, "person.1", false)["features"]!!.jsonArray.map { it.jsonObject["properties"]!!.jsonObject }
        assertEquals(3, features.size)
        val top = features.maxBy { it["order"]!!.jsonPrimitive.content.toInt() }
        assertEquals("person.1", top["person"]!!.jsonPrimitive.content)
    }

    @Test
    fun hiddenPeopleAreNotDrawnAndColoursStayPut() {
        val household = Household(home, listOf(person(1, home), person(2, home)))
        val hiding = household.copy(hidden = setOf("person.1"))
        assertEquals(listOf("person.2"), Markers.place(hiding).map { it.person.id })
        assertEquals(Markers.colors(household), Markers.colors(hiding))
    }

    @Test
    fun noHouseholdIsAnEmptyMap() {
        assertEquals("""{"type":"FeatureCollection","features":[]}""", Markers.geoJson(null, null, false).toString())
    }
}
