package uk.co.aaronburt.mapapp.home

import androidx.annotation.StringRes
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import uk.co.aaronburt.mapapp.R

data class SignInError(@StringRes val message: Int, val detail: String? = null, val needsCertificate: Boolean = false) {
    companion object {
        private val certificateStatuses = setOf(400, 401, 403, 495, 496)

        fun of(error: IOException, hasCertificate: Boolean): SignInError = when {
            error is CertificateUnavailable -> SignInError(R.string.certificate_unavailable, needsCertificate = true)
            error is SignInExpired -> SignInError(R.string.sign_in_code_expired)
            error is UnknownHostException || error is ConnectException || error is SocketTimeoutException ->
                SignInError(R.string.sign_in_unreachable, error.message)
            !hasCertificate && (error is SSLException || (error is SignInRejected && error.status in certificateStatuses)) ->
                SignInError(R.string.sign_in_needs_certificate, describe(error), needsCertificate = true)
            error is SSLException -> SignInError(R.string.sign_in_insecure, describe(error))
            error is SignInRejected -> SignInError(R.string.sign_in_refused, describe(error))
            else -> SignInError(R.string.sign_in_failed, describe(error))
        }

        private fun describe(error: IOException): String =
            if (error is SignInRejected) {
                listOfNotNull("HTTP ${error.status}", error.reason).joinToString(": ")
            } else {
                error.message ?: error.javaClass.simpleName
            }
    }
}
