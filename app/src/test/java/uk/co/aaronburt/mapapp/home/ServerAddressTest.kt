package uk.co.aaronburt.mapapp.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ServerAddressTest {
    @Test
    fun keepsOnlySchemeHostAndPort() {
        assertEquals("https://ha.example.com/", ServerAddress.parse(" https://user:pass@HA.example.com/lovelace?x=1#a ").toString())
        assertEquals("http://192.168.1.20:8123/", ServerAddress.parse("http://192.168.1.20:8123").toString())
    }

    @Test
    fun knowsPlainHttp() {
        assertFalse(ServerAddress.parse("HTTP://ha.example.com")!!.isHttps)
    }

    @Test
    fun rejectsAnythingWithoutAWebScheme() {
        listOf("", "http", "http://", "ha.example.com", "192.168.1.20:8123", "ftp://ha.example.com").forEach {
            assertNull(it, ServerAddress.parse(it))
        }
    }
}
