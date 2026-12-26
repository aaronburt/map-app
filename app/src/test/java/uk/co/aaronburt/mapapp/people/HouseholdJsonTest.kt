package uk.co.aaronburt.mapapp.people

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HouseholdJsonTest {
    @Test
    fun remembersPeopleAsStale() {
        val household = Household(
            Location(51.5, -0.1),
            listOf(Person("person.a", "Ada \"A\"", "Gym", Location(1.0, 2.0), 5000), Person("person.b", "Bo", "home", null, 0)),
        )
        assertEquals(household.copy(stale = true), HouseholdJson.decode(HouseholdJson.encode(household)))
    }

    @Test
    fun ignoresDamagedData() {
        listOf("", "{", "[]", "{}").forEach { assertNull(it, HouseholdJson.decode(it)) }
    }
}
