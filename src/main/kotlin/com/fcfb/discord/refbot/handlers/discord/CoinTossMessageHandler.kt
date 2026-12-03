package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.enums.game.GameStatus
import com.fcfb.discord.refbot.model.enums.message.Error
import com.fcfb.discord.refbot.model.enums.message.Info
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import com.fcfb.discord.refbot.utils.game.GameStateUtils
import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.User

class CoinTossMessageHandler(
    private val gameClient: GameClient,
    private val messageSender: DiscordMessageSender,
    private val gameStateUtils: GameStateUtils,
    private val gameDescriptionUtils: GameDescriptionUtils,
    private val discordMessageHandler: DiscordMessageHandler,
) {
    suspend fun sendCoinTossChoiceMessage(
        client: Kord,
        game: Game,
        message: Message,
    ) {
        discordMessageHandler.sendGameMessage(
            client,
            game,
            Scenario.COIN_TOSS_CHOICE,
            null,
            message,
            null,
            false,
        )
        discordMessageHandler.sendRequestForDefensiveNumber(
            client,
            game,
            Scenario.KICKOFF_NUMBER_REQUEST,
            null,
        )
    }

    suspend fun sendOvertimeCoinTossChoiceMessage(
        client: Kord,
        game: Game,
        message: Message,
    ) {
        discordMessageHandler.sendGameMessage(
            client,
            game,
            Scenario.OVERTIME_COIN_TOSS_CHOICE,
            null,
            message,
            null,
            false,
        )
        discordMessageHandler.sendRequestForDefensiveNumber(
            client,
            game,
            Scenario.DM_NUMBER_REQUEST,
            null,
        )
    }

    suspend fun sendCoinTossOutcomeMessage(
        client: Kord,
        game: Game,
        message: Message,
    ) {
        val coinTossWinningCoachList = fetchCoinTossWinners(client, game, message) ?: return
        val coinTossOutcomeMessage = sendCoinTossOutcomeForGameStatus(message, game.gameStatus, coinTossWinningCoachList) ?: return

        try {
            gameClient.updateRequestMessageId(game.gameId, listOf(coinTossOutcomeMessage))
        } catch (e: Exception) {
            messageSender.sendMessageFromMessageObject(message, Error.FAILED_TO_SEND_NUMBER_REQUEST_MESSAGE.message, null)
        }
    }

    private suspend fun fetchCoinTossWinners(
        client: Kord,
        game: Game,
        message: Message,
    ): List<User?>? {
        return try {
            gameStateUtils.getCoinTossWinners(client, game)
        } catch (e: Exception) {
            messageSender.sendMessageFromMessageObject(message, Error.INVALID_COIN_TOSS_WINNER.message, null)
            null
        }
    }

    private suspend fun sendCoinTossOutcomeForGameStatus(
        message: Message,
        gameStatus: GameStatus?,
        coinTossWinningCoachList: List<User?>,
    ): Message? =
        when (gameStatus) {
            GameStatus.PREGAME ->
                messageSender.sendMessageFromMessageObject(
                    message,
                    Info.COIN_TOSS_OUTCOME.message.format(gameDescriptionUtils.joinMentions(coinTossWinningCoachList)),
                    null,
                )
            GameStatus.END_OF_REGULATION ->
                messageSender.sendMessageFromMessageObject(
                    message,
                    Info.OVERTIME_COIN_TOSS_OUTCOME.message.format(gameDescriptionUtils.joinMentions(coinTossWinningCoachList)),
                    null,
                )
            else -> {
                messageSender.sendMessageFromMessageObject(message, Error.INVALID_GAME_STATUS.message, null)
                null
            }
        }

    suspend fun sendOvertimeCoinTossRequest(
        client: Kord,
        game: Game,
        message: Message,
    ) {
        val coinTossRequestMessage =
            discordMessageHandler.sendGameMessage(
                client,
                game,
                Scenario.OVERTIME_START,
                null,
                message,
                null,
                false,
            )
        try {
            gameClient.updateRequestMessageId(game.gameId, listOf(coinTossRequestMessage))
        } catch (e: Exception) {
            messageSender.sendMessageFromMessageObject(message, Error.FAILED_TO_SEND_NUMBER_REQUEST_MESSAGE.message, null)
        }
    }
}
