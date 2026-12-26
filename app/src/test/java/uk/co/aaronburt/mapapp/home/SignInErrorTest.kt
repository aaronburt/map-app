package uk.co.aaronburt.mapapp.home

import java.io.IOException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.aaronburt.mapapp.R

class SignInErrorTest {
    @Test
    fun asksForACertificateWhenTheServerTurnsTheAppAway() {
        listOf(SignInRejected(400), SignInRejected(403), SSLHandshakeException("certificate required")).forEach {
            assertTrue(SignInError.of(it, hasCertificate = false).needsCertificate)
        }
    }

    @Test
    fun saysWhyWhenACertificateIsAlreadyChosen() {
        val refused = SignInError.of(SignInRejected(403), hasCertificate = true)
        assertEquals("HTTP 403: nope", SignInError.of(SignInRejected(403, "nope"), true).detail)
        assertEquals(R.string.sign_in_refused, refused.message)
        assertEquals("HTTP 403", refused.detail)
        assertFalse(refused.needsCertificate)
        assertEquals(R.string.sign_in_insecure, SignInError.of(SSLHandshakeException("bad"), true).message)
    }

    @Test
    fun tellsApartAnUnreachableServer() {
        assertEquals(R.string.sign_in_unreachable, SignInError.of(UnknownHostException("x"), false).message)
        assertEquals(R.string.sign_in_failed, SignInError.of(IOException("odd"), false).message)
    }
}
