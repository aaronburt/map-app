package uk.co.aaronburt.mapapp.people

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoLinkTest {
    @Test
    fun labelsThePointWithTheName() {
        assertEquals(
            "geo:51.5074,-0.1278?q=51.5074,-0.1278(Maya%20%28work%29%20%26%20co)",
            geoLink(Location(51.5074, -0.1278), "Maya (work) & co"),
        )
    }

    @Test
    fun writesSmallCoordinatesInFull() {
        assertEquals("geo:51.5,-0.00010?q=51.5,-0.00010(Theo)", geoLink(Location(51.5, -0.0001), "Theo"))
    }
}
