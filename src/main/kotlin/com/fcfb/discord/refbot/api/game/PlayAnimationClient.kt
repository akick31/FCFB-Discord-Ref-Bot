package com.fcfb.discord.refbot.api.game

import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.utils.system.Logger
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.isSuccess
import io.ktor.utils.io.core.readBytes

class PlayAnimationClient {
    private val baseUrl = ApiUrlConfig.loadBaseUrl()
    private val httpClient = HttpClientConfig.client

    internal suspend fun getPlayAnimationByPlayId(playId: Int): ByteArray? {
        val endpointUrl = "$baseUrl/play-animation?playId=$playId"
        return getRequest(endpointUrl)
    }

    private suspend fun getRequest(endpointUrl: String): ByteArray? {
        return try {
            val response = httpClient.get(endpointUrl) { timeout { requestTimeoutMillis = ANIMATION_REQUEST_TIMEOUT_MS } }
            if (!response.status.isSuccess()) {
                Logger.error("Failed to make a get request to the play animation endpoint")
                return null
            }
            response.bodyAsChannel().readRemaining().readBytes()
        } catch (e: Exception) {
            Logger.error(e.message ?: "Unknown error occurred while making a get request to the play animation endpoint")
            null
        }
    }

    companion object {
        private const val ANIMATION_REQUEST_TIMEOUT_MS = 30_000L
    }
}
