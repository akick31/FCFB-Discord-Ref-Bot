package com.fcfb.discord.refbot.api.team

import com.fasterxml.jackson.core.type.TypeReference
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.domain.Conference
import io.ktor.client.request.get

class ConferenceClient(
    private val apiExecutor: ApiExecutor,
) {
    private val baseUrl = ApiUrlConfig.loadBaseUrl()
    private val httpClient = HttpClientConfig.client

    internal suspend fun getAllConferences(): Map<List<Conference>?, String?> {
        val endpointUrl = "$baseUrl/conference"
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the conference endpoint",
            { jsonResponse ->
                JacksonConfig().configureConferenceMapping()
                    .readValue(jsonResponse, object : TypeReference<List<Conference>>() {})
            },
            { client -> client.get(endpointUrl) },
        )
    }
}
