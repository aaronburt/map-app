package uk.co.aaronburt.mapapp.home

import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ClientCertificateTest {
    @get:Rule
    val server = MockWebServer()

    private val authority = HeldCertificate.Builder().certificateAuthority(0).build()
    private val phone = HeldCertificate.Builder().signedBy(authority).build()
    private val host = HeldCertificate.Builder().signedBy(authority).addSubjectAlternativeName("localhost").build()
    private val trust = HandshakeCertificates.Builder().addTrustedCertificate(authority.certificate).build()

    @Before
    fun requireAClientCertificate() {
        val certificates = HandshakeCertificates.Builder()
            .heldCertificate(host)
            .addTrustedCertificate(authority.certificate)
            .build()
        server.useHttps(certificates.sslSocketFactory(), false)
        server.requireClientAuth()
    }

    private val withCertificate by lazy {
        OkHttpClient.Builder()
            .clientCertificate("phone", phone.keyPair.private, arrayOf(phone.certificate), trust.trustManager)
            .build()
    }

    private fun address() = server.url("/").newBuilder().host("localhost").build()

    @Test
    fun presentsTheCertificateWhenExchangingTheCode() {
        server.enqueue(MockResponse().setBody("""{"refresh_token":"r"}"""))
        assertEquals("r", HomeAuth(withCertificate, address()).exchange("code"))
        assertEquals(phone.certificate, server.takeRequest().handshake!!.peerCertificates.first())
    }

    @Test
    fun presentsTheCertificateOnTheLiveConnection() {
        server.enqueue(MockResponse().withWebSocketUpgrade(object : WebSocketListener() {}))
        val opened = CountDownLatch(1)
        val socket = withCertificate.newWebSocket(
            Request.Builder().url(address()).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) = opened.countDown()
            },
        )
        assertTrue(opened.await(10, TimeUnit.SECONDS))
        socket.cancel()
        assertEquals(phone.certificate, server.takeRequest().handshake!!.peerCertificates.first())
    }

    @Test
    fun isTurnedAwayWithoutOne() {
        val without = OkHttpClient.Builder().sslSocketFactory(trust.sslSocketFactory(), trust.trustManager).build()
        assertThrows(IOException::class.java) { HomeAuth(without, address()).probe() }
    }
}
