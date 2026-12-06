package com.fcfb.discord.refbot.handlers.api

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.exception.MissingPlatformIdException
import com.fcfb.discord.refbot.handlers.discord.CoinTossMessageHandler
import com.fcfb.discord.refbot.handlers.discord.CommissionerNotificationHandler
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageHandler
import com.fcfb.discord.refbot.handlers.game.GameHandler
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.enums.game.GameStatus
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.utils.game.GameStateUtils
import com.fcfb.discord.refbot.utils.system.Logger
import com.fcfb.discord.refbot.utils.system.SystemUtils
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.thread.TextChannelThread

class DelayOfGameHandler(
    private val discordMessageHandler: DiscordMessageHandler,
    private val coinTossMessageHandler: CoinTossMessageHandler,
    private val commissionerNotificationHandler: CommissionerNotificationHandler,
    private val gameHandler: GameHandler,
    private val systemUtils: SystemUtils,
    private val gameClient: GameClient,
    private val gameStateUtils: GameStateUtils,
) {
    suspend fun notifyDelayOfGame(
        client: Kord,
        game: Game,
        isDelayOfGameOut: Boolean,
    ) {
        if (game.gameStatus == GameStatus.FINAL) {
            Logger.warn("Ignoring delay of game notification for game ${game.gameId} because the game has already ended.")
            return
        }
        val notification =
            if (game.gameStatus != GameStatus.PREGAME) {
                Scenario.DELAY_OF_GAME_NOTIFICATION
            } else {
                Scenario.PREGAME_DELAY_OF_GAME_NOTIFICATION
            }
        try {
            val gameThread = getGameThread(client, game)
            val message =
                systemUtils.retry {
                    discordMessageHandler.sendGameMessage(
                        client,
                        game,
                        notification,
                        null,
                        null,
                        gameThread,
                    )
                }

            when {
                isDelayOfGameOut -> {
                    game.gameStatus = GameStatus.FINAL
                    gameHandler.endGame(client, game, message)
                }
                game.gameStatus == GameStatus.PREGAME -> repostCoinTossPrompt(client, game, gameThread, message)
                else ->
                    discordMessageHandler.sendRequestForDefensiveNumber(
                        client,
                        game,
                        Scenario.DELAY_OF_GAME,
                        null,
                    )
            }
        } catch (e: Exception) {
            Logger.error("Failed to post delay of game notification in game thread for game ${game.gameId} after retrying: ${e.message}")
            notifyCommissionersOfFailedPost(client, game, "delay of game notification", e)
            deliverToCoachesOrThrow(client, game, notification, "delay of game notification", e)
        }
    }

    private suspend fun repostCoinTossPrompt(
        client: Kord,
        game: Game,
        gameThread: TextChannelThread,
        notification: Message,
    ) {
        if (gameStateUtils.isPreGameAfterCoinToss(game)) {
            coinTossMessageHandler.sendCoinTossOutcomeMessage(client, game, notification)
        } else {
            val coinTossRequest =
                systemUtils.retry {
                    discordMessageHandler.sendGameMessage(client, game, Scenario.GAME_START, null, null, gameThread)
                }
            if (!gameClient.updateRequestMessageId(game.gameId, listOf(coinTossRequest))) {
                Logger.warn("Failed to update the request message ID for game ${game.gameId} after the delay of game coin toss prompt")
            }
        }
    }

    suspend fun notifyWarning(
        client: Kord,
        game: Game,
        instance: Int,
    ) {
        val postDescription = "delay of game warning (instance $instance)"
        if (game.gameStatus == GameStatus.FINAL) {
            Logger.warn("Ignoring $postDescription for game ${game.gameId} because the game has already ended.")
            return
        }
        val scenario =
            if (instance == 1) {
                Scenario.FIRST_DELAY_OF_GAME_WARNING
            } else {
                Scenario.SECOND_DELAY_OF_GAME_WARNING
            }
        try {
            val gameThread = getGameThread(client, game)
            systemUtils.retry {
                discordMessageHandler.sendGameMessage(
                    client,
                    game,
                    scenario,
                    null,
                    null,
                    gameThread,
                )
            }
        } catch (e: Exception) {
            Logger.error("Failed to post $postDescription in game thread for game ${game.gameId} after retrying: ${e.message}")
            notifyCommissionersOfFailedPost(client, game, postDescription, e)
            deliverToCoachesOrThrow(client, game, scenario, postDescription, e)
        }
    }

    private suspend fun deliverToCoachesOrThrow(
        client: Kord,
        game: Game,
        scenario: Scenario,
        postDescription: String,
        originalException: Exception,
    ) {
        val dmResult =
            try {
                discordMessageHandler.sendGameMessageToBothCoachesAsDirectMessage(client, game, scenario)
            } catch (dmException: Exception) {
                Logger.error("Failed to DM coaches for $postDescription for game ${game.gameId}: ${dmException.message}")
                emptyList()
            }

        if (dmResult.none { it != null }) {
            throw originalException
        }
    }

    private suspend fun getGameThread(
        client: Kord,
        game: Game,
    ) = client.getChannel(
        Snowflake(game.homePlatformId ?: throw MissingPlatformIdException()),
    ) as TextChannelThread

    private suspend fun notifyCommissionersOfFailedPost(
        client: Kord,
        game: Game,
        postDescription: String,
        e: Exception,
    ) {
        try {
            commissionerNotificationHandler.sendNotificationToCommissioners(
                client,
                "Game ${game.gameId}: failed to post $postDescription after retrying. Error: ${e.message}",
            )
        } catch (notifyException: Exception) {
            Logger.error(
                "Failed to notify commissioners about failed $postDescription for game ${game.gameId}: ${notifyException.message}",
            )
        }
    }
}
