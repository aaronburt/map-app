package uk.co.aaronburt.mapapp.people

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EntitiesTest {
    private val entities = Entities()

    private fun apply(json: String): Household {
        entities.apply(Json.parseToJsonElement(json).jsonObject)
        return entities.household()
    }

    private val start = """{"a":{
        "zone.home":{"s":"1","a":{"latitude":51.5,"longitude":-0.1},"c":"x","lc":1.0},
        "person.theo":{"s":"Gym","a":{"friendly_name":"Theo","latitude":51.51,"longitude":-0.12},"c":"x","lc":100.5,"lu":200.5},
        "person.june":{"s":"home","a":{"friendly_name":"June"},"c":"x","lc":50}}}"""

    @Test
    fun readsPeopleAndHome() {
        val household = apply(start)
        assertEquals(Location(51.5, -0.1), household.home)
        assertEquals(listOf("June", "Theo"), household.people.map { it.name })
        assertEquals(household.home, household.people[0].location)
        assertEquals(50_000L, household.people[0].updated)
        assertEquals(200_500L, household.people[1].updated)
    }

    @Test
    fun appliesMoves() {
        apply(start)
        val moved = apply("""{"c":{"person.theo":{"+":{"s":"not_home","lc":300,"a":{"latitude":52.0}}}}}""").people[1]
        assertEquals(Person("person.theo", "Theo", "not_home", Location(52.0, -0.12), 300_000), moved)
        val lost = apply("""{"c":{"person.theo":{"+":{"lu":400},"-":{"a":["latitude","longitude"]}}}}""").people[1]
        assertNull(lost.location)
        assertEquals(400_000L, lost.updated)
    }

    @Test
    fun keepsTrackOfPictures() {
        apply(start)
        val added = apply("""{"c":{"person.theo":{"+":{"a":{"entity_picture":"/api/image/serve/a/512x512"}}}}}""")
        assertEquals("/api/image/serve/a/512x512", added.people[1].picture)
        assertEquals(added.people, HouseholdJson.decode(HouseholdJson.encode(added))?.people)
        val removed = apply("""{"c":{"person.theo":{"-":{"a":["entity_picture"]}}}}""")
        assertNull(removed.people[1].picture)
    }

    @Test
    fun removesPeople() {
        apply(start)
        assertEquals(listOf("June"), apply("""{"r":["person.theo"]}""").people.map { it.name })
    }

    @Test
    fun ignoresImpossibleLocationsAndUnknownPeople() {
        val household = apply("""{"a":{"person.a":{"s":"x","a":{"latitude":123,"longitude":0},"lc":1}},"c":{"person.b":{"+":{"s":"y"}}}}""")
        assertEquals(listOf("a"), household.people.map { it.name })
        assertNull(household.people[0].location)
    }

    @Test
    fun usesTheWholeFirstCharacterAsTheInitial() {
        assertEquals("É", Person("p", " élan", "", null, 0).initial)
        assertEquals("😀", Person("p", "😀 Sam", "", null, 0).initial)
        assertEquals("?", Person("p", " ", "", null, 0).initial)
    }
}
