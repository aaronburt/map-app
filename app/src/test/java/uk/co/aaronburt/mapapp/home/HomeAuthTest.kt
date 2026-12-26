package uk.co.aaronburt.mapapp.home

import java.io.File
import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeAuthTest {
    @get:Rule
    val server = MockWebServer()

    private val auth by lazy { HomeAuth(OkHttpClient(), server.url("/")) }

    @Test
    fun asksHomeAssistantToReturnToTheApp() {
        val url = auth.authorizeUrl("abc")
        assertEquals("/auth/authorize", url.encodedPath)
        assertEquals("abc", url.queryParameter("state"))
        assertEquals(HomeAuth.CLIENT_ID, url.queryParameter("client_id"))
        assertEquals(HomeAuth.REDIRECT_URI, url.queryParameter("redirect_uri"))
    }

    @Test
    fun exchangesTheCodeForARefreshToken() {
        server.enqueue(MockResponse().setBody("""{"access_token":"a","refresh_token":"r","expires_in":1800}"""))
        assertEquals("r", auth.exchange("the code"))
        val request = server.takeRequest()
        assertEquals("/auth/token", request.path)
        val body = request.body.readUtf8()
        assertTrue(body, body.contains("grant_type=authorization_code") && body.contains("code=the%20code"))
    }

    @Test
    fun refreshesAccess() {
        server.enqueue(MockResponse().setBody("""{"access_token":"a","expires_in":1800}"""))
        assertEquals("a", auth.refresh("r"))
        assertTrue(server.takeRequest().body.readUtf8().contains("refresh_token=r"))
    }

    @Test
    fun onlyHomeAssistantCanEndTheSession() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":"invalid_grant"}"""))
        assertThrows(SignInExpired::class.java) { auth.refresh("r") }
        server.enqueue(MockResponse().setResponseCode(400).setBody("<html>No required SSL certificate was sent</html>"))
        assertThrows(SignInRejected::class.java) { auth.refresh("r") }
    }

    @Test
    fun revokesTheRefreshToken() {
        server.enqueue(MockResponse())
        auth.revoke("r")
        val request = server.takeRequest()
        assertEquals("/auth/revoke", request.path)
        assertEquals("token=r", request.body.readUtf8())
    }

    @Test
    fun reportsRejection() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("{}"))
        assertEquals(400, assertThrows(SignInRejected::class.java) { auth.exchange("x") }.status)
    }

    @Test
    fun reportsRepliesThatAreNotFromHomeAssistant() {
        listOf("<html></html>", "[]", "{}", """{"refresh_token":{}}""", "").forEach {
            server.enqueue(MockResponse().setBody(it))
            assertThrows(it, IOException::class.java) { auth.exchange("x") }
        }
    }

    @Test
    fun webPageNamesTheReturnAddress() {
        val head = File("../docs/index.html").readText().take(10_000)
        assertTrue(head.contains("""<link rel="redirect_uri" href="${HomeAuth.REDIRECT_URI}">"""))
    }

    @Test
    fun recognisesHomeAssistantBeforeSigningIn() {
        server.enqueue(MockResponse().setBody("""{"providers":[],"preselect_remember_me":true}"""))
        auth.probe()
        server.enqueue(MockResponse().setBody("""[{"type":"homeassistant"}]"""))
        auth.probe()
        server.enqueue(MockResponse().setBody("<html>Router</html>"))
        assertThrows(NotHomeAssistant::class.java) { auth.probe() }
    }
}
