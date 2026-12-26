package uk.co.aaronburt.mapapp.home

import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertificateException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.aaronburt.mapapp.R

class SignInErrorTest {
    private val internet = listOf(InetAddress.getByName("93.184.216.34"))
    private val home = listOf(InetAddress.getByName("192.168.1.20"))

    private fun of(
        error: IOException,
        server: String = "https://ha.example.com",
        addresses: List<InetAddress> = internet,
        hasCertificate: Boolean = false,
    ) = SignInError.of(error, server.toHttpUrl(), addresses, hasCertificate)

    @Test
    fun pointsOutAPublicNameThatLeadsHome() {
        listOf(SocketTimeoutException(), SSLException("x"), SignInRejected(403)).forEach {
            val error = of(it, addresses = home, hasCertificate = true)
            assertEquals(R.string.sign_in_home_network, error.message)
        }
    }

    @Test
    fun trustsSomeoneWhoTypedAHomeAddress() {
        assertEquals(R.string.sign_in_refused, of(SignInRejected(500), "http://192.168.1.20:8123", home).message)
        assertEquals(R.string.sign_in_home_network, of(ConnectException(), "http://192.168.1.20:8123", home).message)
    }

    @Test
    fun knowsHomeNetworkRanges() {
        listOf("10.0.0.1", "172.20.1.1", "192.168.0.9", "100.101.1.1", "fd00::1").forEach {
            assertTrue(it, SignInError.isHomeNetwork(InetAddress.getByName(it)))
        }
        listOf("93.184.216.34", "100.1.1.1", "2606:4700::1").forEach {
            assertFalse(it, SignInError.isHomeNetwork(InetAddress.getByName(it)))
        }
    }

    @Test
    fun suggestsTheLikelyMistake() {
        assertEquals(R.string.sign_in_not_found, of(UnknownHostException()).message)
        assertEquals(R.string.sign_in_try_port, of(ConnectException()).message)
        assertEquals(R.string.sign_in_unreachable, of(ConnectException(), "https://ha.example.com:8443").message)
        assertEquals(R.string.sign_in_try_http, of(SSLException("Unable to parse TLS packet header")).message)
        assertEquals(R.string.sign_in_try_https, of(IOException("unexpected end of stream on x"), "http://ha.example.com").message)
        assertEquals(R.string.sign_in_not_home_assistant, of(NotHomeAssistant(), hasCertificate = true).message)
        assertEquals(R.string.sign_in_wrong_name, of(SSLPeerUnverifiedException("x")).message)
    }

    @Test
    fun doesNotAskForACertificateWhenTheServerIsUntrusted() {
        val error = of(SSLHandshakeException("x").apply { initCause(CertificateException()) })
        assertEquals(R.string.sign_in_untrusted, error.message)
        assertFalse(error.needsCertificate)
    }

    @Test
    fun asksForACertificateWhenTheServerTurnsTheAppAway() {
        listOf(SignInRejected(400), SignInRejected(403), SSLHandshakeException("certificate required")).forEach {
            assertTrue(of(it).needsCertificate)
        }
        val refused = of(SignInRejected(403, "nope"), hasCertificate = true)
        assertEquals(R.string.sign_in_refused, refused.message)
        assertEquals("HTTP 403: nope", refused.detail)
    }
}
