package uk.co.aaronburt.mapapp.people

import java.io.IOException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test

class HouseholdSocketTest {
    @get:Rule
    val server = MockWebServer()

    private val received = LinkedBlockingQueue<String>()

    private fun serve(vararg replies: String) {
        server.enqueue(
            MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                private val remaining = ArrayDeque(replies.toList())

                override fun onOpen(webSocket: WebSocket, response: Response) {
                    webSocket.send("""{"type":"auth_required"}""")
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    received += text
                    remaining.removeFirstOrNull()?.lines()?.forEach(webSocket::send)
                }
            }),
        )
    }

    private fun <T> run(block: suspend () -> T): T = runBlocking { withTimeout(10_000) { block() } }

    private fun next() = received.poll(5, TimeUnit.SECONDS)

    @Test
    fun followsPeopleOnly() {
        serve(
            """{"type":"auth_ok"}""",
            """{"id":1,"type":"result","success":true,"result":[{"entity_id":"light.a"},{"entity_id":"person.a"}]}""",
            """{"id":2,"type":"result","success":true,"result":null}
{"id":2,"type":"event","event":{"a":{"person.a":{"s":"home","a":{"friendly_name":"Ada"},"lc":1}}}}""",
        )
        val household = run { HouseholdSocket(OkHttpClient(), server.url("/")).watch("secret").first() }
        assertEquals(listOf("Ada"), household.people.map { it.name })
        assertEquals("/api/websocket", server.takeRequest().path)
        assertEquals("""{"type":"auth","access_token":"secret"}""", next())
        assertEquals("""{"id":1,"type":"get_states"}""", next())
        assertEquals("""{"id":2,"type":"subscribe_entities","entity_ids":["person.a","zone.home"]}""", next())
    }

    private val tracked =
        """{"id":1,"type":"result","success":true,"result":[{"entity_id":"person.a","attributes":{"source":"device_tracker.p"}}]}"""

    private val event = """{"id":3,"type":"event","event":{"a":{"person.a":{"s":"home","a":{"source":"device_tracker.p"},"lc":1},"sensor.b":{"s":"50","lc":1}}}}"""

    @Test
    fun followsThePhonesSensors() {
        serve(
            """{"type":"auth_ok"}""",
            tracked,
            """{"id":2,"type":"result","success":true,"result":[{"entity_id":"device_tracker.p","device_id":"d","unique_id":"x"},{"entity_id":"sensor.b","device_id":"d","unique_id":"w_battery_level"},{"entity_id":"sensor.other","device_id":"e","unique_id":"w_activity"}]}""",
            event,
        )
        val household = run { HouseholdSocket(OkHttpClient(), server.url("/")).watch("secret").first() }
        assertEquals(50, household.people.single().extras.battery)
        repeat(2) { next() }
        assertEquals("""{"id":2,"type":"config/entity_registry/list"}""", next())
        assertEquals(
            """{"id":3,"type":"subscribe_entities","entity_ids":["person.a","zone.home","device_tracker.p","sensor.b"]}""",
            next(),
        )
    }

    @Test
    fun carriesOnWithoutTheRegistry() {
        serve("""{"type":"auth_ok"}""", tracked, """{"id":2,"type":"result","success":false,"error":{}}""", event)
        val household = run { HouseholdSocket(OkHttpClient(), server.url("/")).watch("secret").first() }
        assertEquals(null, household.people.single().extras.battery)
    }

    @Test
    fun failsWhenRefusedOrConfused() {
        listOf(
            """{"type":"auth_invalid","message":"no"}""",
            "not json",
            """{"id":1,"type":"result","success":false,"error":{}}""",
        ).forEach {
            serve(it)
            assertThrows(it, IOException::class.java) {
                run { HouseholdSocket(OkHttpClient(), server.url("/")).watch("secret").collect() }
            }
        }
    }

    @Test
    fun failsWhenTheServerIsNotHomeAssistant() {
        server.enqueue(MockResponse().setBody("hello"))
        assertThrows(IOException::class.java) {
            run { HouseholdSocket(OkHttpClient(), server.url("/")).watch("secret").collect() }
        }
    }
}
