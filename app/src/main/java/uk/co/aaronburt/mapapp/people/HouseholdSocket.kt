package uk.co.aaronburt.mapapp.people

import java.io.IOException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
        var sent = 0
        var people = emptyList<String>()
        var trackers = emptyList<String>()
        var asked = 0
        var listed = 0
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
                    "auth_ok" -> {
                        listed = ++sent
                        socket.send {
                            put("id", listed)
                            put("type", "get_states")
                        }
                    }
                    "result" -> {
                        val id = message["id"]?.jsonPrimitive?.intOrNull
                        val success = message["success"]?.jsonPrimitive?.booleanOrNull == true
                        when {
                            id == asked -> {
                                val entries = message["result"] as? JsonArray
                                if (success && entries != null) entities.sensors = Registry.sensors(entries, trackers)
                                subscribe(socket)
                            }
                            !success -> close(IOException("Request refused"))
                            id == listed -> find(socket, message)
                        }
                    }
                    "event" -> {
                        entities.apply(message["event"]?.jsonObject ?: return)
                        trySend(entities.household())
                    }
                }
            }

            private fun find(socket: WebSocket, message: JsonObject) {
                val states = message["result"]?.jsonArray.orEmpty().map { it.jsonObject }
                    .filter { state -> state["entity_id"]?.jsonPrimitive?.content?.let(Entities::isPerson) == true }
                people = states.mapNotNull { it["entity_id"]?.jsonPrimitive?.content }
                trackers = states.flatMap { Registry.trackers(it["attributes"] as? JsonObject) }.distinct()
                if (trackers.isEmpty()) {
                    subscribe(socket)
                } else {
                    asked = ++sent
                    socket.send {
                        put("id", asked)
                        put("type", "config/entity_registry/list")
                    }
                }
            }

            private fun subscribe(socket: WebSocket) {
                val extra = trackers + entities.sensors.values.flatMap { with(Registry) { it.all() } }
                socket.send {
                    put("id", ++sent)
                    put("type", "subscribe_entities")
                    putJsonArray("entity_ids") { (people + HOME_ZONE + extra.distinct()).forEach { add(it) } }
                }
            }
        }
        val request = Request.Builder().url(server.newBuilder().addPathSegments("api/websocket").build()).build()
        val socket = http.newWebSocket(request, listener)
        awaitClose { socket.cancel() }
    }.conflate()

    private fun WebSocket.send(build: JsonObjectBuilder.() -> Unit) = send(buildJsonObject(build).toString())
}
