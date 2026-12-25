package uk.co.aaronburt.mapapp.map

import java.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

enum class TileCheck { Connected, Unreachable, NotShortbread }

object TileServer {
    fun parse(input: String): HttpUrl? = input.trim().toHttpUrlOrNull()

    fun check(http: OkHttpClient, url: HttpUrl): TileCheck = try {
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            when {
                !response.isSuccessful -> TileCheck.Unreachable
                isShortbread(response.body?.string().orEmpty()) -> TileCheck.Connected
                else -> TileCheck.NotShortbread
            }
        }
    } catch (_: IOException) {
        TileCheck.Unreachable
    }

    fun isShortbread(tileJson: String): Boolean {
        val root = try {
            Json.parseToJsonElement(tileJson) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        } ?: return false
        if ((root["tiles"] as? JsonArray).isNullOrEmpty()) return false
        val layers = root["vector_layers"] as? JsonArray ?: return true
        val ids = layers.mapNotNull { ((it as? JsonObject)?.get("id") as? JsonPrimitive)?.contentOrNull }
        return "streets" in ids && "water_polygons" in ids
    }
}
