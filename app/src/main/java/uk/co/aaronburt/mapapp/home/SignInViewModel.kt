package uk.co.aaronburt.mapapp.home

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import uk.co.aaronburt.mapapp.R

class SignInViewModel(application: Application) : AndroidViewModel(application) {
    private val store = SessionStore(application)

    var session by mutableStateOf(store.session)
        private set
    var address by mutableStateOf(store.pending?.server?.toString()?.removeSuffix("/").orEmpty())
        private set
    var certificate by mutableStateOf(store.pending?.certificate)
        private set
    var warningFor by mutableStateOf<HttpUrl?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<SignInError?>(null)
        private set
    private var awaitingBrowser = false

    fun typeAddress(value: String) {
        address = value
        error = null
    }

    fun chooseCertificate(alias: String?) {
        certificate = alias
        error = null
    }

    fun signIn(open: (String) -> Unit) {
        val server = ServerAddress.parse(address) ?: return fail(R.string.address_invalid)
        if (server.isHttps || store.acceptsPlainHttp(server)) start(server, open) else warningFor = server
    }

    fun acceptWarning(open: (String) -> Unit) {
        val server = warningFor ?: return
        warningFor = null
        store.acceptPlainHttp(server)
        start(server, open)
    }

    fun dismissWarning() {
        warningFor = null
    }

    fun signOut() {
        val ended = session ?: return
        address = ended.server.toString().removeSuffix("/")
        certificate = ended.certificate
        store.session = null
        store.pending = null
        session = null
        error = null
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HomeAuth(HomeHttp.client(getApplication(), ended.certificate), ended.server).revoke(ended.refreshToken)
            } catch (_: IOException) {
            }
        }
    }

    fun changeSessionCertificate(alias: String?) {
        val current = session ?: return
        if (alias == null) return
        val updated = current.copy(certificate = alias)
        store.session = updated
        session = updated
    }

    fun signedOut(@StringRes reason: Int) {
        val ended = session ?: return
        address = ended.server.toString().removeSuffix("/")
        certificate = ended.certificate
        store.session = null
        session = null
        fail(reason)
    }

    fun browserMissing() {
        awaitingBrowser = false
        fail(R.string.no_browser)
    }

    fun resumed() {
        if (!awaitingBrowser || session != null || busy) return
        awaitingBrowser = false
        fail(R.string.sign_in_not_returned)
    }

    fun finish(reply: Uri) {
        if (busy || session != null) return
        awaitingBrowser = false
        val pending = store.pending
        if (pending == null || reply.getQueryParameter("state") != pending.state) return fail(R.string.sign_in_old)
        val code = reply.getQueryParameter("code") ?: return fail(R.string.sign_in_failed)
        busy = true
        error = null
        viewModelScope.launch {
            try {
                session = withContext(Dispatchers.IO) {
                    val http = HomeHttp.client(getApplication(), pending.certificate)
                    val token = HomeAuth(http, pending.server).exchange(code)
                    Session(pending.server, pending.certificate, token).also {
                        store.session = it
                        store.pending = null
                    }
                }
            } catch (failure: IOException) {
                error = explain(failure, pending.server, pending.certificate)
            } catch (failure: GeneralSecurityException) {
                error = SignInError(R.string.sign_in_failed, failure.message)
            } finally {
                busy = false
            }
        }
    }

    private fun start(server: HttpUrl, open: (String) -> Unit) {
        val state = ByteArray(24).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
        val chosen = certificate
        store.pending = PendingSignIn(server, chosen, state)
        error = null
        busy = true
        viewModelScope.launch {
            try {
                val url = withContext(Dispatchers.IO) {
                    val auth = HomeAuth(HomeHttp.client(getApplication(), chosen), server)
                    auth.probe()
                    auth.authorizeUrl(state).toString()
                }
                awaitingBrowser = true
                open(url)
            } catch (failure: IOException) {
                error = explain(failure, server, chosen)
            } finally {
                busy = false
            }
        }
    }

    private suspend fun explain(failure: IOException, server: HttpUrl, certificate: String?): SignInError {
        val addresses = withContext(Dispatchers.IO) {
            try {
                InetAddress.getAllByName(server.host).toList()
            } catch (_: UnknownHostException) {
                emptyList()
            }
        }
        return SignInError.of(failure, server, addresses, certificate != null)
    }

    private fun fail(@StringRes message: Int) {
        error = SignInError(message)
    }
}
