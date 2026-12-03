package com.fcfb.discord.refbot.api.game

import com.fasterxml.jackson.core.type.TypeReference
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUrlConfig
import com.fcfb.discord.refbot.api.utils.HttpClientConfig
import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.dto.PagedResponse
import com.fcfb.discord.refbot.model.dto.StartRequest
import com.fcfb.discord.refbot.model.enums.game.GameType
import com.fcfb.discord.refbot.model.enums.game.TVChannel
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.Subdivision
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.entity.Message
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class GameClient(
    private val apiExecutor: ApiExecutor,
    private val httpClient: HttpClient = HttpClientConfig.client,
    private val baseUrl: String = ApiUrlConfig.loadBaseUrl(),
) {
    internal suspend fun startGame(
        subdivision: Subdivision,
        homeTeam: String,
        awayTeam: String,
        tvChannel: TVChannel?,
        gameType: GameType,
    ): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-creation"
        return startGameRequest(endpointUrl, subdivision, homeTeam, awayTeam, tvChannel, gameType)
    }

    internal suspend fun startOvertimeGame(
        subdivision: Subdivision,
        homeTeam: String,
        awayTeam: String,
        tvChannel: TVChannel?,
        gameType: GameType,
    ): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-creation/overtime"
        return startGameRequest(endpointUrl, subdivision, homeTeam, awayTeam, tvChannel, gameType)
    }

    internal suspend fun updateRequestMessageId(
        gameId: Int,
        numberRequestMessageList: List<Message?>,
    ): Boolean {
        val requestMessageIds = numberRequestMessageList.joinToString(",") { it?.id?.value.toString() }
        val endpointUrl = "$baseUrl/game/request-message?gameId=$gameId&requestMessageId=$requestMessageIds"
        return putRequestStatus(endpointUrl)
    }

    internal suspend fun updateLastMessageTimestamp(gameId: Int): Boolean {
        val endpointUrl = "$baseUrl/game/last-message-timestamp?gameId=$gameId"
        return putRequestStatus(endpointUrl)
    }

    internal suspend fun resetDelayOfGameTimer(gameId: Int): Boolean {
        val endpointUrl = "$baseUrl/game/reset-delay-of-game-timer?gameId=$gameId"
        return putRequestStatus(endpointUrl)
    }

    internal suspend fun getGameByRequestMessageId(messageId: String): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game/request-message?requestMessageId=$messageId"
        return getRequest(endpointUrl)
    }

    internal suspend fun callCoinToss(
        gameId: Int,
        coinTossCall: String,
    ): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-coin-toss/call?gameId=$gameId&coinTossCall=$coinTossCall"
        return putRequest(endpointUrl)
    }

    internal suspend fun makeCoinTossChoice(
        gameId: Int,
        coinTossChoice: String,
    ): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-coin-toss/choice?gameId=$gameId&coinTossChoice=$coinTossChoice"
        return putRequest(endpointUrl)
    }

    internal suspend fun makeOvertimeCoinTossChoice(
        gameId: Int,
        coinTossChoice: String,
    ): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-coin-toss/overtime-choice?gameId=$gameId&coinTossChoice=$coinTossChoice"
        return putRequest(endpointUrl)
    }

    internal suspend fun endGame(channelId: ULong): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-finalization?channelId=$channelId"
        return postRequest(endpointUrl)
    }

    internal suspend fun reopenGame(gameId: Int): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-finalization/reopen?gameId=$gameId"
        return postRequest(endpointUrl)
    }

    internal suspend fun endAllGames(): Map<List<Game>?, String?> {
        val endpointUrl = "$baseUrl/game-finalization/all"
        return postRequestList(endpointUrl)
    }

    internal suspend fun deleteGame(channelId: ULong): Int? {
        val endpointUrl = "$baseUrl/game?channelId=$channelId"
        return deleteRequest(endpointUrl)
    }

    internal suspend fun restartGame(channelId: ULong): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game-creation/restart?channelId=$channelId"
        return postRequest(endpointUrl)
    }

    internal suspend fun getGameByPlatformId(platformId: String): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game/platform?platformId=$platformId"
        return getRequest(endpointUrl)
    }

    internal suspend fun getGameByGameId(gameId: String): Map<Game?, String?> {
        val endpointUrl = "$baseUrl/game/ongoing?id=$gameId"
        return getRequest(endpointUrl)
    }

    internal suspend fun getAllOngoingGames(): Map<List<Game>?, String?> {
        val endpointUrl = "$baseUrl/game?category=ONGOING"
        return getRequestList(endpointUrl)
    }

    internal suspend fun subCoach(
        team: String,
        discordId: String,
        gameId: Int,
    ): Map<Game?, String?> {
        val endpointUrl =
            "$baseUrl/game/sub?gameId=$gameId&" +
                "team=${
                    withContext(Dispatchers.IO) {
                        URLEncoder.encode(team, StandardCharsets.UTF_8.toString())
                    }
                }&discordId=$discordId"
        return putRequest(endpointUrl)
    }

    internal suspend fun markCloseGamePinged(gameId: Int): Boolean {
        val endpointUrl = "$baseUrl/game/close-game-pinged?gameId=$gameId"
        return putRequestStatus(endpointUrl, expectedStatus = 204)
    }

    internal suspend fun markUpsetAlertPinged(gameId: Int): Boolean {
        val endpointUrl = "$baseUrl/game/upset-alert-pinged?gameId=$gameId"
        return putRequestStatus(endpointUrl, expectedStatus = 204)
    }

    internal suspend fun startWeek(
        season: Int,
        week: Int,
    ): Map<String?, String?> {
        val endpointUrl = "$baseUrl/start-game-week-job?season=$season&week=$week"
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while starting week",
            { jsonResponse ->
                val node = JacksonConfig().configureGameMapping().readTree(jsonResponse)
                node.get("job_id")?.asText() ?: node.get("jobId")?.asText()
            },
            { client -> client.post(endpointUrl) },
        )
    }

    internal suspend fun getGameWeekJobStatus(jobId: String): Map<String, Any?>? {
        val endpointUrl = "$baseUrl/start-game-week-job/status?jobId=$jobId"
        return try {
            val response =
                httpClient.get(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            val jsonResponse = response.bodyAsText()
            val objectMapper = JacksonConfig().configureGameMapping()
            objectMapper.readValue(jsonResponse, object : com.fasterxml.jackson.core.type.TypeReference<Map<String, Any?>>() {})
        } catch (e: Exception) {
            Logger.error("Error polling job status: ${e.message}")
            null
        }
    }

    internal suspend fun retryFailedGames(jobId: String): Map<String?, String?> {
        val endpointUrl = "$baseUrl/start-game-week-job/retry?jobId=$jobId"
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while retrying failed games",
            { jsonResponse ->
                val node = JacksonConfig().configureGameMapping().readTree(jsonResponse)
                node.get("job_id")?.asText() ?: node.get("jobId")?.asText()
            },
            { client -> client.post(endpointUrl) },
        )
    }

    private suspend fun startGameRequest(
        endpointUrl: String,
        subdivision: Subdivision,
        homeTeam: String,
        awayTeam: String,
        tvChannel: TVChannel?,
        gameType: GameType,
    ): Map<Game?, String?> {
        val startRequest =
            StartRequest(
                homePlatform = Platform.DISCORD,
                awayPlatform = Platform.DISCORD,
                subdivision = subdivision,
                homeTeam = homeTeam,
                awayTeam = awayTeam,
                tvChannel = tvChannel,
                gameType = gameType,
            )
        return postRequestWithBody(endpointUrl, startRequest)
    }

    private suspend fun putRequest(endpointUrl: String): Map<Game?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a put request to the game endpoint",
            { jsonResponse ->
                JacksonConfig().configureGameMapping().readValue(jsonResponse, Game::class.java)
            },
            { client -> client.put(endpointUrl) },
        )
    }

    private suspend fun putRequestStatus(
        endpointUrl: String,
        expectedStatus: Int = 200,
    ): Boolean {
        return try {
            val response = httpClient.put(endpointUrl)
            response.status.value == expectedStatus
        } catch (e: Exception) {
            Logger.error(e.message ?: "Unknown error occurred while making a put request to the game endpoint")
            false
        }
    }

    private suspend fun postRequest(endpointUrl: String): Map<Game?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a post request to the game endpoint",
            { jsonResponse ->
                JacksonConfig().configureGameMapping().readValue(jsonResponse, Game::class.java)
            },
            { client -> client.post(endpointUrl) },
        )
    }

    private suspend fun postRequestList(endpointUrl: String): Map<List<Game>?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a post request to the game endpoint",
            { jsonResponse ->
                val objectMapper = JacksonConfig().configureGameMapping()
                val gameListType = objectMapper.typeFactory.constructCollectionType(List::class.java, Game::class.java)
                objectMapper.readValue(jsonResponse, gameListType)
            },
            { client -> client.post(endpointUrl) },
        )
    }

    private suspend fun postRequestWithBody(
        endpointUrl: String,
        body: Any,
    ): Map<Game?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a post request to the game endpoint",
            { jsonResponse ->
                JacksonConfig().configureGameMapping().readValue(jsonResponse, Game::class.java)
            },
            { client ->
                client.post(endpointUrl) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            },
        )
    }

    private suspend fun getRequest(endpointUrl: String): Map<Game?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the game endpoint",
            { jsonResponse ->
                JacksonConfig().configureGameMapping().readValue(jsonResponse, Game::class.java)
            },
            { client ->
                client.get(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            },
        )
    }

    private suspend fun getRequestList(endpointUrl: String): Map<List<Game>?, String?> {
        return apiExecutor.execute(
            httpClient,
            "Unknown error occurred while making a get request to the game endpoint",
            { jsonResponse ->
                val pagedResponse: PagedResponse<Game> =
                    JacksonConfig().configureGameMapping().readValue(jsonResponse, object : TypeReference<PagedResponse<Game>>() {})
                pagedResponse.content
            },
            { client ->
                client.get(endpointUrl) {
                    contentType(ContentType.Application.Json)
                }
            },
        )
    }

    private suspend fun deleteRequest(endpointUrl: String): Int? {
        return try {
            val response = httpClient.delete(endpointUrl)
            return response.status.value
        } catch (e: Exception) {
            Logger.error(e.message ?: "Unknown error occurred while making a delete request to the game endpoint")
            null
        }
    }
}
