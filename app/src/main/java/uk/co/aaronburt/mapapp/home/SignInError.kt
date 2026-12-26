package uk.co.aaronburt.mapapp.home

import androidx.annotation.StringRes
import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLPeerUnverifiedException
import okhttp3.HttpUrl
import uk.co.aaronburt.mapapp.R

data class SignInError(@StringRes val message: Int, val detail: String? = null, val needsCertificate: Boolean = false) {
    companion object {
        private const val HOME_ASSISTANT_PORT = 8123
        private val certificateStatuses = setOf(400, 401, 403, 495, 496)
        private val notHttpsReplies = listOf("WRONG_VERSION_NUMBER", "packet header", "plaintext connection", "Unrecognized SSL message")
        private val localSuffixes = listOf(".local", ".lan", ".home", ".internal", ".home.arpa")

        fun of(error: IOException, server: HttpUrl, addresses: List<InetAddress>, hasCertificate: Boolean): SignInError {
            val causes = generateSequence<Throwable>(error) { it.cause }.take(8).toList()
            val silent = error is ConnectException || error is NoRouteToHostException || error is SocketTimeoutException
            val home = addresses.isNotEmpty() && addresses.all(::isHomeNetwork)
            return when {
                error is CertificateUnavailable -> SignInError(R.string.certificate_unavailable, needsCertificate = true)
                error is SignInExpired -> SignInError(R.string.sign_in_code_expired)
                error is UnknownHostException -> SignInError(R.string.sign_in_not_found)
                causes.any { it is CertPathValidatorException || it is CertificateException } ->
                    SignInError(R.string.sign_in_untrusted)
                home && (silent || looksPublic(server.host)) -> SignInError(R.string.sign_in_home_network, describe(error))
                error is SSLPeerUnverifiedException -> SignInError(R.string.sign_in_wrong_name)
                server.isHttps && causes.any { cause -> notHttpsReplies.any { cause.message.orEmpty().contains(it, true) } } ->
                    SignInError(R.string.sign_in_try_http)
                !server.isHttps && plainHttpRefused(error) -> SignInError(R.string.sign_in_try_https)
                silent && server.port == HttpUrl.defaultPort(server.scheme) -> SignInError(R.string.sign_in_try_port)
                silent -> SignInError(R.string.sign_in_unreachable)
                !hasCertificate && (error is SSLException || (error is SignInRejected && error.status in certificateStatuses)) ->
                    SignInError(R.string.sign_in_needs_certificate, describe(error), needsCertificate = true)
                error is NotHomeAssistant || (error is SignInRejected && error.status == 404) ->
                    SignInError(R.string.sign_in_not_home_assistant)
                error is SSLException -> SignInError(R.string.sign_in_insecure, describe(error))
                error is SignInRejected -> SignInError(R.string.sign_in_refused, describe(error))
                else -> SignInError(R.string.sign_in_failed, describe(error))
            }
        }

        fun isHomeNetwork(address: InetAddress): Boolean {
            if (address.isSiteLocalAddress || address.isLinkLocalAddress) return true
            val bytes = address.address
            val first = bytes[0].toInt() and 0xff
            return if (bytes.size == 4) {
                first == 100 && (bytes[1].toInt() and 0xc0) == 64
            } else {
                first and 0xfe == 0xfc
            }
        }

        private fun looksPublic(host: String): Boolean =
            '.' in host && ':' !in host && !host.all { it.isDigit() || it == '.' } && localSuffixes.none(host::endsWith)

        private fun plainHttpRefused(error: IOException): Boolean =
            (error is SignInRejected && error.status == 400) || error.message.orEmpty().startsWith("unexpected end of stream")

        private fun describe(error: IOException): String =
            if (error is SignInRejected) {
                listOfNotNull("HTTP ${error.status}", error.reason).joinToString(": ")
            } else {
                error.message ?: error.javaClass.simpleName
            }
    }
}
