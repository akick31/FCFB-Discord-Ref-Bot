package com.fcfb.discord.refbot.api.game

import com.fasterxml.jackson.core.type.TypeReference
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.play.PlayCall
import com.fcfb.discord.refbot.model.enums.play.RunoffType
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put

class PlayClient(
    private val apiExecutor: ApiExecutor,
) {
    private val baseUrl = ApiUrlConfig.loadBaseUrl()
    private val httpClient = HttpClientConfig.client

    internal suspend fun rollbackPlay(gameId: Int): Map<Play?, String?> {
        val endpointUrl = "$baseUrl/play/rollback?gameId=$gameId"
        return putRequest(endpointUrl)
    }

    internal suspend fun submitDefensiveNumber(
        gameId: Int,
        defensiveSubmitter: String,
        defensiveSubmitterId: String,
        defensiveNumber: Int,
        timeoutCalled: Boolean,
    ): Map<Play?, String?> {
        val endpointUrl =
            "$baseUrl/play/submit_defense?" +
                "gameId=$gameId&" +
                "defensiveSubmitter=$defensiveSubmitter&" +
                "defensiveSubmitterId=$defensiveSubmitterId&" +
                "defensiveNumber=$defensiveNumber&" +
                "timeoutCalled=$timeoutCalled"
        return postRequest(endpointUrl)
    }

    internal suspend fun submitOffensiveNumber(
        gameId: Int,
        offensiveSubmitter: String,
        offensiveSubmitterId: String,
        offensiveNumber: Int?,
        playCall: PlayCall,
        runoffType: RunoffType,
        offensiveTimeoutCalled: Boolean,
    ): Map<Play?, String?> {
        val endpointUrl =
            if (offensiveNumber == null) {
                "$baseUrl/play/submit_offense?" +
                    "gameId=$gameId&" +
                    "offensiveSubmitter=$offensiveSubmitter&" +
                    "offensiveSubmitterId=$offensiveSubmitterId&" +
                    "playCall=$playCall&" +
                    "runoffType=$runoffType&" +
                    "timeoutCalled=$offensiveTimeoutCalled"
            } else {
                "$baseUrl/play/submit_offense?" +
                    "gameId=$gameId&" +
                    "offensiveSubmitter=$offensiveSubmitter&" +
                    "offensiveSubmitterId=$offensiveSubmitterId&" +
                    "offensiveNumber=$offensiveNumber&" +
                    "playCall=$playCall&" +
                    "runoffType=$runoffType&" +
                    "timeoutCalled=$offensiveTimeoutCalled"
            }

        return putRequest(endpointUrl)
    }

    internal suspend fun getPreviousPlay(gameId: Int): Map<Play?, String?> {
        val endpointUrl = "$baseUrl/play/previous?gameId=$gameId"
        return getRequest(endpointUrl, object : TypeReference<Play>() {})
    }

    internal suspend fun getCurrentPlay(gameId: Int): Map<Play?, String?> {
        val endpointUrl = "$baseUrl/play/current?gameId=$gameId"
        return getRequest(endpointUrl, object : TypeReference<Play>() {})
    }

    internal suspend fun getDelayOfGameCountsByWeek(
        season: Int,
        week: Int,
    ): Map<Map<String, Int>?, String?> {
        val endpointUrl = "$baseUrl/play/delay-of-game?season=$season&week=$week"
        return getRequest(endpointUrl, object : TypeReference<Map<String, Int>>() {})
    }

    private suspend fun postRequest(endpointUrl: String): Map<Play?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a post request to the play endpoint",
            { jsonResponse ->
                JacksonConfig().configurePlayMapping().readValue(jsonResponse, Play::class.java)
            },
            { client -> client.post(endpointUrl) },
        )
    }

    private suspend fun putRequest(endpointUrl: String): Map<Play?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a put request to the play endpoint",
            { jsonResponse ->
                JacksonConfig().configurePlayMapping().readValue(jsonResponse, Play::class.java)
            },
            { client -> client.put(endpointUrl) },
        )
    }

    private suspend fun <T : Any> getRequest(
        endpointUrl: String,
        typeRef: TypeReference<T>,
    ): Map<T?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the play endpoint",
            { jsonResponse ->
                JacksonConfig().configurePlayMapping().readValue(jsonResponse, typeRef)
            },
            { client -> client.get(endpointUrl) },
        )
    }
}
