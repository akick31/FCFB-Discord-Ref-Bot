package com.fcfb.discord.refbot.api.team

import com.fasterxml.jackson.core.type.TypeReference
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.domain.Team
import com.fcfb.discord.refbot.model.enums.user.CoachPosition
import io.ktor.client.request.get
import io.ktor.client.request.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class TeamClient(
    private val apiExecutor: ApiExecutor,
) {
    private val baseUrl = ApiUrlConfig.loadBaseUrl()
    private val httpClient = HttpClientConfig.client

    internal suspend fun hireCoach(
        teamName: String,
        discordId: String,
        coachPosition: CoachPosition,
        processedBy: String,
    ): Map<Team?, String?> {
        val endpointUrl =
            "$baseUrl/team/hire?" +
                "team=${
                    withContext(Dispatchers.IO) {
                        URLEncoder.encode(teamName, StandardCharsets.UTF_8.toString())
                    }
                }&" +
                "discordId=$discordId&" +
                "coachPosition=$coachPosition&" +
                "processedBy=$processedBy"
        return postRequest(endpointUrl)
    }

    internal suspend fun hireInterimCoach(
        teamName: String,
        discordId: String,
        processedBy: String,
    ): Map<Team?, String?> {
        val endpointUrl =
            "$baseUrl/team/hire/interim?" +
                "team=${
                    withContext(Dispatchers.IO) {
                        URLEncoder.encode(teamName, StandardCharsets.UTF_8.toString())
                    }
                }&" +
                "discordId=$discordId&" +
                "processedBy=$processedBy"
        return postRequest(endpointUrl)
    }

    internal suspend fun fireCoach(
        teamName: String,
        processedBy: String,
    ): Map<Team?, String?> {
        val endpointUrl =
            "$baseUrl/team/fire?" +
                "team=${
                    withContext(Dispatchers.IO) {
                        URLEncoder.encode(teamName, StandardCharsets.UTF_8.toString())
                    }
                }&" +
                "processedBy=$processedBy"
        return postRequest(endpointUrl)
    }

    internal suspend fun getTeamByName(teamName: String): Map<Team?, String?> {
        val endpointUrl =
            "$baseUrl/team/name?" +
                "name=${
                    withContext(Dispatchers.IO) {
                        URLEncoder.encode(teamName, StandardCharsets.UTF_8.toString())
                    }
                }"
        return getRequest(endpointUrl)
    }

    internal suspend fun getAllTeams(): Map<List<Team>?, String?> {
        val endpointUrl = "$baseUrl/team/active"
        return getAllRequest(endpointUrl)
    }

    private suspend fun getAllRequest(endpointUrl: String): Map<List<Team>?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the team endpoint",
            { jsonResponse ->
                JacksonConfig().configureTeamMapping()
                    .readValue(jsonResponse, object : TypeReference<List<Team>>() {})
            },
            { client -> client.get(endpointUrl) },
        )
    }

    private suspend fun getRequest(endpointUrl: String): Map<Team?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the team endpoint",
            { jsonResponse ->
                JacksonConfig().configureTeamMapping().readValue(jsonResponse, Team::class.java)
            },
            { client -> client.get(endpointUrl) },
        )
    }

    private suspend fun postRequest(endpointUrl: String): Map<Team?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a post request to the team endpoint",
            { jsonResponse ->
                JacksonConfig().configureTeamMapping().readValue(jsonResponse, Team::class.java)
            },
            { client -> client.post(endpointUrl) },
        )
    }
}
