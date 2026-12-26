package uk.co.aaronburt.mapapp.home

import java.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class SignInRejected(val status: Int, val reason: String? = null) : IOException("Rejected with status $status")

class NotHomeAssistant : IOException("Not Home Assistant")

class SignInExpired : IOException("Signed out by the server")

class HomeAuth(private val http: OkHttpClient, private val server: HttpUrl) {
    fun authorizeUrl(state: String): HttpUrl = server.newBuilder()
        .addPathSegments("auth/authorize")
        .addQueryParameter("response_type", "code")
        .addQueryParameter("client_id", CLIENT_ID)
        .addQueryParameter("redirect_uri", REDIRECT_URI)
        .addQueryParameter("state", state)
        .build()

    fun probe() {
        val request = Request.Builder().url(server.newBuilder().addPathSegments("auth/providers").build()).build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw SignInRejected(response.code)
            val reply = try {
                Json.parseToJsonElement(response.body?.string().orEmpty())
            } catch (_: IllegalArgumentException) {
                throw NotHomeAssistant()
            }
            if (reply !is JsonArray && (reply as? JsonObject)?.containsKey("providers") != true) throw NotHomeAssistant()
        }
    }

    fun exchange(code: String): String = post(
        "auth/token",
        "grant_type" to "authorization_code",
        "code" to code,
        "client_id" to CLIENT_ID,
    ).text("refresh_token")

    fun refresh(refreshToken: String): String = post(
        "auth/token",
        "grant_type" to "refresh_token",
        "refresh_token" to refreshToken,
        "client_id" to CLIENT_ID,
    ).text("access_token")

    fun revoke(refreshToken: String) {
        val form = FormBody.Builder().add("token", refreshToken).build()
        val request = Request.Builder().url(server.newBuilder().addPathSegments("auth/revoke").build()).post(form).build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw SignInRejected(response.code)
        }
    }

    private fun post(path: String, vararg fields: Pair<String, String>): JsonObject {
        val form = FormBody.Builder().apply { fields.forEach { (name, value) -> add(name, value) } }.build()
        val request = Request.Builder().url(server.newBuilder().addPathSegments(path).build()).post(form).build()
        return http.newCall(request).execute().use { response ->
            val reply = try {
                Json.parseToJsonElement(response.body?.string().orEmpty()).jsonObject
            } catch (error: IllegalArgumentException) {
                if (!response.isSuccessful) throw SignInRejected(response.code)
                throw IOException("Unexpected reply", error)
            }
            if ((reply["error"] as? JsonPrimitive)?.contentOrNull == "invalid_grant") throw SignInExpired()
            if (!response.isSuccessful) throw SignInRejected(response.code, reply.optional("error_description") ?: reply.optional("error"))
            reply
        }
    }

    private fun JsonObject.optional(name: String): String? = (get(name) as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.text(name: String): String = optional(name) ?: throw IOException("Missing $name")

    companion object {
        const val CLIENT_ID = "https://aaronburt.github.io/map-app/"
        const val REDIRECT_URI = "uk.co.aaronburt.mapapp://auth"
    }
}
