package uk.co.aaronburt.mapapp.people

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureTest {
    private val server = "https://home.example:8123/".toHttpUrl()

    @Test
    fun loadsPicturesFromTheServerOnly() {
        assertEquals(
            "https://home.example:8123/api/image/serve/abc/512x512",
            pictureUrl(server, "/api/image/serve/abc/512x512").toString(),
        )
        assertEquals("https://home.example:8123/local/a.jpg", pictureUrl(server, "https://home.example:8123/local/a.jpg").toString())
        listOf(
            "https://elsewhere.example/a.jpg",
            "//elsewhere.example/a.jpg",
            "http://home.example:8123/a.jpg",
            "https://home.example/a.jpg",
            "data:image/png;base64,AAAA",
            " ",
        ).forEach { assertNull(it, pictureUrl(server, it)) }
    }

    @Test
    fun downloadsWithoutTheSignIn() {
        MockWebServer().use { web ->
            web.enqueue(MockResponse().setBody("picture"))
            web.enqueue(MockResponse().setResponseCode(404))
            val http = OkHttpClient()

            assertArrayEquals("picture".toByteArray(), downloadPicture(http, web.url("/a")))
            assertNull(downloadPicture(http, web.url("/b")))
            assertNull(web.takeRequest().getHeader("Authorization"))
        }
    }
}
