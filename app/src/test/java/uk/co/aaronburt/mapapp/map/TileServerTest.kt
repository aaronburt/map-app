package uk.co.aaronburt.mapapp.map

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TileServerTest {
    @get:Rule
    val server = MockWebServer()

    private fun check(response: MockResponse): TileCheck {
        server.enqueue(response)
        return TileServer.check(OkHttpClient(), server.url("/tilejson.json"))
    }

    @Test
    fun acceptsShortbreadTiles() {
        val json = """{"tiles":["https://t/{z}/{x}/{y}"],"vector_layers":[{"id":"streets"},{"id":"water_polygons"}]}"""
        assertEquals(TileCheck.Connected, check(MockResponse().setBody(json)))
    }

    @Test
    fun tellsOtherThingsApart() {
        listOf("<html>", "[]", "{}", """{"tiles":[]}""", """{"tiles":["x"],"vector_layers":[{"id":"roads"}]}""").forEach {
            assertEquals(it, TileCheck.NotShortbread, check(MockResponse().setBody(it)))
        }
        assertEquals(TileCheck.Unreachable, check(MockResponse().setResponseCode(404)))
    }

    @Test
    fun needsAWebAddress() {
        assertNull(TileServer.parse("tiles.example.com"))
        assertEquals("https://tiles.example.com/a.json?k=1", TileServer.parse(" https://tiles.example.com/a.json?k=1 ").toString())
    }
}
