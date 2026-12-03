package com.fcfb.discord.refbot.config.server

import com.fcfb.discord.refbot.handlers.api.DelayOfGameHandler
import com.fcfb.discord.refbot.handlers.api.GameFinalizationRollbackHandler
import com.fcfb.discord.refbot.handlers.api.GameModeHandler
import com.fcfb.discord.refbot.handlers.api.StartGameHandler
import com.fcfb.discord.refbot.handlers.discord.CommissionerNotificationHandler
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.dto.GameFinalizationRollbackDTO
import com.fcfb.discord.refbot.model.dto.SignupInfoDTO
import com.fcfb.discord.refbot.utils.health.HealthChecks
import com.fcfb.discord.refbot.utils.system.DiscordReadinessState
import com.fcfb.discord.refbot.utils.system.Logger
import com.fcfb.discord.refbot.utils.system.Properties
import dev.kord.core.Kord
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.gson.gson
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.netty.NettyApplicationEngine
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.request.receiveNullable
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import java.security.MessageDigest

class KtorServerConfig(
    private val commissionerNotificationHandler: CommissionerNotificationHandler,
    private val delayOfGameHandler: DelayOfGameHandler,
    private val startGameHandler: StartGameHandler,
    private val gameModeHandler: GameModeHandler,
    private val healthChecks: HealthChecks,
    private val discordReadinessState: DiscordReadinessState,
    private val gameFinalizationRollbackHandler: GameFinalizationRollbackHandler,
) {
    companion object {
        private const val READINESS_POLL_INTERVAL_MS = 500L
        private const val READINESS_MAX_WAIT_MS = 30_000L
    }

    private var server: NettyApplicationEngine? = null

    private suspend fun awaitDiscordReady() {
        var waited = 0L
        while (!discordReadinessState.isReady() && waited < READINESS_MAX_WAIT_MS) {
            delay(READINESS_POLL_INTERVAL_MS)
            waited += READINESS_POLL_INTERVAL_MS
        }
        if (!discordReadinessState.isReady()) {
            Logger.warn("Discord client still not ready after ${READINESS_MAX_WAIT_MS}ms wait, proceeding anyway.")
        }
    }

    fun startKtorServer(
        client: Kord,
        heartbeatJob: Job?,
        restartJob: Job?,
    ) {
        Logger.info("Starting Ktor server...")
        server =
            embeddedServer(Netty, port = Properties().getServerPort()) {
                configureServer(client, heartbeatJob, restartJob)
            }.start(wait = false)
        Logger.info("Ktor server started!")
    }

    fun stopKtorServer() {
        Logger.info("Stopping Ktor server...")
        server?.stop(gracePeriodMillis = 1000, timeoutMillis = 5000)
        Logger.info("Ktor server stopped!")
    }

    internal fun Application.configureServer(
        client: Kord,
        heartbeatJob: Job?,
        restartJob: Job?,
    ) {
        install(ContentNegotiation) {
            gson {
                configureForGamePayloads()
            }
        }

        val serviceKey = Properties().getServiceKey()
        val serverUrl = "/fcfb_discord"
        routing {
            post("$serverUrl/start_game") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val game = call.receive<Game>()
                    val gameThread = startGameHandler.startGameThread(client, game)
                    if (gameThread == null) {
                        Logger.error("Could not create a game thread for ${game.homeTeam} vs ${game.awayTeam}")
                        call.respond(HttpStatusCode.InternalServerError, "Error processing request: could not create the game thread")
                    } else {
                        call.respondText(gameThread)
                    }
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Error processing request: ${e.message}")
                }
            }

            post("$serverUrl/delay_of_game") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val isDelayOfGameOut: Boolean =
                        call.request.queryParameters["isDelayOfGameOut"]?.toBoolean()
                            ?: false
                    val game = call.receive<Game>()
                    delayOfGameHandler.notifyDelayOfGame(client, game, isDelayOfGameOut)
                    call.respondText("Delay of game notification sent for game ${game.gameId}")
                    Logger.info("Delay of game notification sent for game ${game.gameId}")
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Error processing request: ${e.message}")
                    Logger.error("Error processing delay of game: ${e.message}")
                }
            }

            post("$serverUrl/delay_of_game_warning") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val game = call.receive<Game>()
                    val instance = call.request.queryParameters["instance"]?.toIntOrNull()

                    if (instance != 1 && instance != 2) {
                        call.respond(HttpStatusCode.BadRequest, "Missing or invalid 'instance' parameter")
                        return@post
                    }

                    delayOfGameHandler.notifyWarning(client, game, instance)
                    call.respondText("Delay of game warning notification sent for game ${game.gameId}")
                    Logger.info(
                        "Delay of game warning notification sent.\n" +
                            "Game ID: ${game.gameId}\n" +
                            "Home Team: ${game.homeTeam}\n" +
                            "Away Team: ${game.awayTeam}\n" +
                            "Instance: $instance\n",
                    )
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Error processing request: ${e.message}")
                    Logger.error(
                        "Error processing delay of game warning.\n" +
                            "Error: ${e.message}\n",
                    )
                }
            }

            post("$serverUrl/game_mode") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val game = call.receive<Game>()
                    gameModeHandler.notifyGameModeChange(client, game)
                    call.respondText("Game mode change announced for game ${game.gameId}")
                    Logger.info("Game mode change announced for game ${game.gameId}")
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Error processing request: ${e.message}")
                    Logger.error("Error announcing game mode change: ${e.message}")
                }
            }

            post("$serverUrl/game_finalization_rollback") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val request = requireNotNull(call.receiveNullable<GameFinalizationRollbackDTO>())
                    gameFinalizationRollbackHandler.notifyRollback(client, request)
                    call.respondText("Finalization rollback reported")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    when (e) {
                        is BadRequestException, is ContentTransformationException, is IllegalArgumentException ->
                            call.respond(HttpStatusCode.BadRequest, "Invalid finalization rollback notification")
                        else -> {
                            Logger.error("Unable to report finalization rollback", e)
                            call.respond(HttpStatusCode.InternalServerError, "Unable to report finalization rollback")
                        }
                    }
                }
            }

            post("$serverUrl/new_signup") {
                if (!call.verifyServiceKey(serviceKey)) return@post
                awaitDiscordReady()
                try {
                    val signupInfo = call.receive<SignupInfoDTO>()
                    val messageContent =
                        """
                        New signup with the Discord tag of `${signupInfo.discordTag}` received. Their team choices are:
                        1. ${signupInfo.teamChoiceOne}
                        2. ${signupInfo.teamChoiceTwo}
                        3. ${signupInfo.teamChoiceThree}
                        """.trimIndent()
                    commissionerNotificationHandler.sendNotificationToCommissioners(client, messageContent)
                    call.respondText("Commissioners notified new signup for ${signupInfo.discordTag}")
                } catch (e: Exception) {
                    call.respond(HttpStatusCode.BadRequest, "Error processing request: ${e.message}")
                }
            }

            get("$serverUrl/health") {
                healthChecks.healthChecks(client, heartbeatJob, restartJob).let { health ->
                    call.respond(health)
                }
            }
        }
    }
}

/** Constant-time check of the inbound service key; separated out so it can be unit tested without a running server. */
fun isValidServiceKey(
    provided: String?,
    expected: String,
): Boolean = provided != null && MessageDigest.isEqual(provided.toByteArray(), expected.toByteArray())

private suspend fun ApplicationCall.verifyServiceKey(expected: String): Boolean {
    if (isValidServiceKey(request.header("X-Service-Key"), expected)) return true
    Logger.error("Rejected a request to ${request.local.uri} with a missing or invalid X-Service-Key")
    respond(HttpStatusCode.Unauthorized, "Invalid or missing service key")
    return false
}
