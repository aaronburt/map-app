package uk.co.aaronburt.mapapp.people

import java.io.IOException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class HouseholdSocket(private val http: OkHttpClient, private val server: HttpUrl) {
    fun watch(accessToken: String): Flow<Household> = callbackFlow {
        val entities = Entities()
        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    receive(webSocket, Json.parseToJsonElement(text).jsonObject)
                } catch (error: IllegalArgumentException) {
                    close(IOException("Unexpected message", error))
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                close(IOException("Closed with $code"))
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(IOException("Connection lost", t))
            }

            private fun receive(socket: WebSocket, message: JsonObject) {
                when (message["type"]?.jsonPrimitive?.content) {
                    "auth_required" -> socket.send {
                        put("type", "auth")
                        put("access_token", accessToken)
                    }
                    "auth_invalid" -> close(IOException("Access refused"))
                    "auth_ok" -> socket.send {
                        put("id", LIST)
                        put("type", "get_states")
                    }
                    "result" -> when {
                        message["success"]?.jsonPrimitive?.booleanOrNull != true -> close(IOException("Request refused"))
                        message["id"]?.jsonPrimitive?.intOrNull == LIST -> subscribe(socket, message)
                    }
                    "event" -> {
                        entities.apply(message["event"]?.jsonObject ?: return)
                        trySend(entities.household())
                    }
                }
            }

            private fun subscribe(socket: WebSocket, message: JsonObject) {
                val people = message["result"]?.jsonArray.orEmpty()
                    .mapNotNull { it.jsonObject["entity_id"]?.jsonPrimitive?.content }
                    .filter(Entities::isPerson)
                socket.send {
                    put("id", WATCH)
                    put("type", "subscribe_entities")
                    putJsonArray("entity_ids") { (people + HOME_ZONE).forEach { add(it) } }
                }
            }
        }
        val request = Request.Builder().url(server.newBuilder().addPathSegments("api/websocket").build()).build()
        val socket = http.newWebSocket(request, listener)
        awaitClose { socket.cancel() }
    }.conflate()

    private fun WebSocket.send(build: JsonObjectBuilder.() -> Unit) = send(buildJsonObject(build).toString())

    private companion object {
        const val LIST = 1
        const val WATCH = 2
    }
}
