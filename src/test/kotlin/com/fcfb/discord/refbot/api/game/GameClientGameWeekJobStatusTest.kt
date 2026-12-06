package com.fcfb.discord.refbot.api.game

import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUtils
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GameClientGameWeekJobStatusTest {
    private val status = AtomicInteger(200)
    private val requestCount = AtomicInteger(0)
    private val serviceKeys = ConcurrentLinkedQueue<String>()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val httpClient =
        HttpClient(CIO) {
            defaultRequest { header("X-Service-Key", "test-service-key") }
        }
    private lateinit var client: GameClient

    private fun responseBody(): String =
        if (status.get() == 200) {
            """{"status":"COMPLETED","total_games":2,"started_games":2,"failed_games":0,"current_index":2}"""
        } else {
            """{"error":"Request rejected"}"""
        }

    @BeforeTest
    fun startServer() {
        server.createContext("/") { exchange ->
            serviceKeys.add(exchange.requestHeaders.getFirst("X-Service-Key") ?: "")
            requestCount.incrementAndGet()
            val body = responseBody().toByteArray()
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.sendResponseHeaders(status.get(), body.size.toLong())
            exchange.responseBody.use { it.write(body) }
            exchange.close()
        }
        server.start()
        client = GameClient(ApiExecutor(ApiUtils()), httpClient, "http://127.0.0.1:${server.address.port}/api/v1/arceus")
    }

    @AfterTest
    fun closeResources() {
        httpClient.close()
        server.stop(0)
    }

    @Test
    fun parsesJobStatusOnSuccess() =
        runBlocking {
            val result = client.getGameWeekJobStatus("job-123")

            assertNotNull(result)
            assertEquals("COMPLETED", result["status"])
            assertEquals(2, result["total_games"])
            assertEquals(2, result["started_games"])
            assertEquals(0, result["failed_games"])
            assertEquals("test-service-key", serviceKeys.single())
            assertEquals(1, requestCount.get())
        }

    @Test
    fun returnsNullWhenBackendFails() =
        runBlocking {
            status.set(500)

            assertNull(client.getGameWeekJobStatus("job-123"))
            assertEquals("test-service-key", serviceKeys.single())
        }
}
