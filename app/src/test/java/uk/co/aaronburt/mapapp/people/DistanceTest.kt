package uk.co.aaronburt.mapapp.people

import org.junit.Assert.assertEquals
import org.junit.Test

class DistanceTest {
    @Test
    fun measuresAcrossTheEarth() {
        val london = Location(51.5074, -0.1278)
        assertEquals(343_556.0, london.metresTo(Location(48.8566, 2.3522)), 500.0)
        assertEquals(0.0, london.metresTo(london), 0.0)
        assertEquals(222.4, Location(0.0, 179.999).metresTo(Location(0.0, -179.999)), 0.1)
    }

    @Test
    fun roundsForReading() {
        assertEquals(Distance(120.0, DistanceUnit.Metre), Distance.of(123.0, false))
        assertEquals(Distance(1.0, DistanceUnit.Kilometre), Distance.of(996.0, false))
        assertEquals(Distance(2.4, DistanceUnit.Kilometre), Distance.of(2_449.0, false))
        assertEquals(Distance(124.0, DistanceUnit.Kilometre), Distance.of(123_600.0, false))
        assertEquals(Distance(400.0, DistanceUnit.Foot), Distance.of(123.0, true))
        assertEquals(Distance(1.5, DistanceUnit.Mile), Distance.of(2_414.0, true))
    }

    @Test
    fun scaleFitsTheBar() {
        assertEquals(Distance(500.0, DistanceUnit.Metre), Distance.scale(6.0, 100.0, false))
        assertEquals(Distance(1.0, DistanceUnit.Kilometre), Distance.scale(10.0, 100.0, false))
        assertEquals(Distance(1000.0, DistanceUnit.Foot), Distance.scale(6.0, 100.0, true))
        for (zoom in 0..22) for (imperial in listOf(true, false)) {
            val perDp = Distance.metresPerDp(54.0, zoom.toDouble())
            val width = Distance.scale(perDp, 100.0, imperial).metres / perDp
            assertEquals("zoom $zoom", 70.0, width, 51.0)
        }
    }
}
