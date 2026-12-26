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
    fun readsWhatThePhoneShares() {
        entities.sensors = mapOf(
            "device_tracker.phone" to Sensors("sensor.level", "sensor.state", null, "sensor.activity", "sensor.address"),
        )
        val june = apply(
            """{"a":{
            "person.june":{"s":"home","a":{"source":"device_tracker.router","device_trackers":["device_tracker.router","device_tracker.phone"],"gps_accuracy":12},"lc":1},
            "device_tracker.router":{"s":"home","a":{"speed":-1},"lc":1},
            "sensor.level":{"s":"82","lc":1},"sensor.state":{"s":"charging","lc":1},
            "sensor.activity":{"s":"in_vehicle","lc":1},"sensor.address":{"s":"1 Some Street\nSomewhere","lc":1}}}""",
        ).people.single()
        val expected = Extras(82, true, "In vehicle", accuracy = 12.0, address = "1 Some Street, Somewhere")
        assertEquals(expected, june.extras)
        val household = entities.household()
        assertEquals(expected, HouseholdJson.decode(HouseholdJson.encode(household))?.people?.single()?.extras)
        val gone = apply("""{"c":{"sensor.level":{"+":{"s":"unavailable"}},"sensor.activity":{"+":{"s":"unknown"}}}}""")
        assertEquals(Extras(accuracy = 12.0, address = expected.address), gone.people.single().extras)
    }

    @Test
    fun namesHeadings() {
        assertEquals(listOf(0, 1, 0, 6), listOf(0.0, 50.0, 359.0, 270.0).map(::compassPoint))
    }

    @Test
    fun hidesPeopleWithoutALocationUntilAsked() {
        val household = apply("""{"a":{"person.a":{"s":"not_home","a":{},"lc":1}}}""")
        val person = household.people.single()
        assertEquals(emptyList<Person>(), household.visible)
        assertEquals(listOf(person), household.choosing(person, true).visible)
        assertEquals(emptyList<Person>(), household.choosing(person, true).choosing(person, false).visible)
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
