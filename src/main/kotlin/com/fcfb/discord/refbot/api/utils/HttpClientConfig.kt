package com.fcfb.discord.refbot.api.utils

import com.fcfb.discord.refbot.utils.system.Properties
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.engine.cio.endpoint
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.serialization.jackson.jackson

object HttpClientConfig {
    /** One shared client for the whole bot: a per-caller client would spin up a separate engine and connection pool. */
    val client: HttpClient by lazy { buildClient() }

    private fun buildClient(): HttpClient {
        val serviceKey = Properties().getServiceKey()
        return HttpClient(CIO) {
            defaultRequest {
                header("X-Service-Key", serviceKey)
            }
            engine {
                maxConnectionsCount = 64
                endpoint {
                    maxConnectionsPerRoute = 8
                    connectTimeout = 30_000
                    requestTimeout = 300_000
                    keepAliveTime = 60_000
                }
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 300_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 300_000
            }

            install(ContentNegotiation) {
                jackson {}
            }
        }
    }
}
