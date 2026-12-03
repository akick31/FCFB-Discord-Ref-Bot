package com.fcfb.discord.refbot.api.user

import com.fasterxml.jackson.core.type.TypeReference
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.domain.FCFBUser
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.http.ContentType
import io.ktor.http.contentType

class FCFBUserClient(
    private val apiExecutor: ApiExecutor,
) {
    private val baseUrl = ApiUrlConfig.loadBaseUrl()
    private val httpClient = HttpClientConfig.client

    internal suspend fun getUserByDiscordId(discordId: String): Map<FCFBUser?, String?> {
        val endpointUrl = "$baseUrl/user/discord?discordId=$discordId"
        return getRequest(endpointUrl)
    }

    internal suspend fun getAllUsers(): Map<List<FCFBUser>?, String?> {
        val endpointUrl = "$baseUrl/user/all"
        return getRequestList(endpointUrl)
    }

    internal suspend fun generateApiKey(userId: Long): Map<String?, String?> {
        val endpointUrl = "$baseUrl/user/api-key/for-user?userId=$userId"
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while generating an API key",
            { jsonResponse ->
                JacksonConfig().configureFCFBUserMapping().readTree(jsonResponse).get("apiKey")?.asText()
            },
            { client ->
                client.post(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            },
        )
    }

    private suspend fun getRequest(endpointUrl: String): Map<FCFBUser?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the user endpoint",
            { jsonResponse ->
                JacksonConfig().configureFCFBUserMapping().readValue(jsonResponse, FCFBUser::class.java)
            },
            { client ->
                client.get(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            },
        )
    }

    private suspend fun getRequestList(endpointUrl: String): Map<List<FCFBUser>?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the user endpoint",
            { jsonResponse ->
                JacksonConfig().configureFCFBUserMapping()
                    .readValue(jsonResponse, object : TypeReference<List<FCFBUser>>() {})
            },
            { client ->
                client.get(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            },
        )
    }
}
