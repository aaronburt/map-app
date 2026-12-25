package uk.co.aaronburt.mapapp.home

import android.content.Context
import androidx.core.content.edit
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

data class Session(
    val server: HttpUrl,
    val certificate: String?,
    val refreshToken: String,
    val signedInAt: Long = System.currentTimeMillis(),
)

data class PendingSignIn(val server: HttpUrl, val certificate: String?, val state: String)

class SessionStore(context: Context) {
    private val store = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    var session: Session?
        get() {
            val server = store.getString("server", null)?.toHttpUrlOrNull() ?: return null
            val token = store.getString("token", null)?.let(Vault::open) ?: return null
            if (!store.contains("signed_in_at")) store.edit { putLong("signed_in_at", System.currentTimeMillis()) }
            return Session(server, store.getString("certificate", null), token, store.getLong("signed_in_at", 0))
        }
        set(value) = store.edit {
            putString("server", value?.server?.toString())
            putString("certificate", value?.certificate)
            putString("token", value?.refreshToken?.let(Vault::seal))
            if (value == null) remove("signed_in_at") else putLong("signed_in_at", value.signedInAt)
        }

    var pending: PendingSignIn?
        get() {
            val server = store.getString("pending_server", null)?.toHttpUrlOrNull() ?: return null
            val state = store.getString("pending_state", null) ?: return null
            return PendingSignIn(server, store.getString("pending_certificate", null), state)
        }
        set(value) = store.edit {
            putString("pending_server", value?.server?.toString())
            putString("pending_certificate", value?.certificate)
            putString("pending_state", value?.state)
        }

    fun acceptsPlainHttp(server: HttpUrl): Boolean =
        server.toString() in store.getStringSet("plain_http", null).orEmpty()

    fun acceptPlainHttp(server: HttpUrl) = store.edit {
        putStringSet("plain_http", store.getStringSet("plain_http", null).orEmpty() + server.toString())
    }
}
