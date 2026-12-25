package uk.co.aaronburt.mapapp.update

import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class Release(val version: String, val notes: List<String>, val apk: String, val checksum: String) {
    fun isNewerThan(current: String): Boolean {
        val mine = parts(current) ?: return false
        val theirs = parts(version) ?: return false
        return theirs.first > mine.first || (theirs.first == mine.first && theirs.second > mine.second)
    }

    companion object {
        private const val DOWNLOADS = "https://github.com/aaronburt/map-app/releases/download/"
        private val CREDIT = Regex(" by @\\S+ in https://\\S+$")

        fun parse(text: String): Release? {
            val root = try {
                Json.parseToJsonElement(text) as? JsonObject
            } catch (_: IllegalArgumentException) {
                null
            } ?: return null
            val version = root["tag_name"].text()?.removePrefix("v")?.takeIf { parts(it) != null } ?: return null
            val assets = (root["assets"] as? JsonArray).orEmpty().mapNotNull { asset ->
                val item = asset as? JsonObject ?: return@mapNotNull null
                val name = item["name"].text() ?: return@mapNotNull null
                val url = item["browser_download_url"].text()?.takeIf { it.startsWith(DOWNLOADS) } ?: return@mapNotNull null
                name to url
            }.toMap()
            val apk = "MapApp-$version.apk"
            return Release(
                version = version,
                notes = root["body"].text().orEmpty().lines()
                    .filter { it.startsWith("* ") }
                    .map { it.removePrefix("* ").trim().replace(CREDIT, "") },
                apk = assets[apk] ?: return null,
                checksum = assets["$apk.sha256"] ?: return null,
            )
        }

        fun sha256(bytes: ByteArray): String = hex(MessageDigest.getInstance("SHA-256").digest(bytes))

        fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

        private fun parts(version: String): Pair<Int, Int>? {
            val numbers = version.split(".").map { it.toIntOrNull() ?: return null }
            return if (numbers.size == 2) numbers[0] to numbers[1] else null
        }

        private fun JsonElement?.text(): String? = (this as? JsonPrimitive)?.contentOrNull
    }
}
