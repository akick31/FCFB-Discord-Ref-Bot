package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.ScorebugClient
import com.fcfb.discord.refbot.exception.DefensiveNumberRequestFailedException
import com.fcfb.discord.refbot.exception.GameMessageFailedException
import com.fcfb.discord.refbot.exception.InvalidGameThreadException
import com.fcfb.discord.refbot.exception.MissingPlatformIdException
import com.fcfb.discord.refbot.exception.MissingPlayResultException
import com.fcfb.discord.refbot.exception.OffensiveNumberRequestFailedException
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameType
import com.fcfb.discord.refbot.model.enums.message.Error
import com.fcfb.discord.refbot.model.enums.message.Info
import com.fcfb.discord.refbot.model.enums.message.MessageType
import com.fcfb.discord.refbot.model.enums.play.ActualResult
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import com.fcfb.discord.refbot.utils.system.Logger
import com.fcfb.discord.refbot.utils.system.SystemUtils
import com.kotlindiscord.kord.extensions.utils.getJumpUrl
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.cache.data.EmbedData
import dev.kord.core.entity.Message
import dev.kord.core.entity.User
import dev.kord.core.entity.channel.MessageChannel
import dev.kord.core.entity.channel.thread.TextChannelThread
import net.logstash.logback.argument.StructuredArguments.kv

class DiscordMessageHandler(
    private val gameClient: GameClient,
    private val scorebugClient: ScorebugClient,
    private val commissionerNotificationHandler: CommissionerNotificationHandler,
    private val gameDescriptionUtils: GameDescriptionUtils,
    private val systemUtils: SystemUtils,
    private val textChannelThreadHandler: TextChannelThreadHandler,
    private val messageSender: DiscordMessageSender,
    private val contentBuilder: GameMessageContentBuilder,
    private val scorePoster: GameScorePoster,
) {
    companion object {
        private const val OFFENSIVE_NUMBER_REQUEST_RETRIES = 12
        private const val OFFENSIVE_NUMBER_REQUEST_INITIAL_DELAY_MS = 10_000L
        private const val OFFENSIVE_NUMBER_REQUEST_MAX_DELAY_MS = 30_000L
        private const val PLAY_OUTCOME_POST_RETRIES = 8
        private const val DEFENSIVE_NUMBER_REQUEST_RETRIES = 6
        private const val DISCORD_POST_INITIAL_DELAY_MS = 5_000L
        private const val DISCORD_POST_MAX_DELAY_MS = 30_000L
        private const val ANIMATED_POST_RETRIES = 3
        private const val ANIMATED_POST_INITIAL_DELAY_MS = 2_000L
    }

    suspend fun sendGameAnnouncement(
        client: Kord,
        game: Game,
        messageContent: String,
    ): Message {
        val channel =
            textChannelThreadHandler.getTextChannelThreadById(
                client,
                Snowflake(
                    game.homePlatformId ?: game.awayPlatformId ?: throw MissingPlatformIdException(),
                ),
            )

        val homeCoaches = game.homeCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        val awayCoaches = game.awayCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        var updatedMessageContent = gameDescriptionUtils.joinMentions(homeCoaches)
        updatedMessageContent += gameDescriptionUtils.joinMentions(awayCoaches)
        updatedMessageContent += "\n\n" + messageContent

        return messageSender.sendMessageFromTextChannelObject(channel, updatedMessageContent, null)
    }

    suspend fun sendGameMessage(
        client: Kord,
        game: Game,
        scenario: Scenario,
        play: Play?,
        message: Message?,
        gameThread: TextChannelThread?,
        timeoutCalled: Boolean = false,
        includePings: Boolean = true,
    ): Message {
        if (message != null && gameThread == null) {
            val (messageContent, embedData) =
                contentBuilder.createGameMessage(client, game, scenario, play, timeoutCalled, includePings).first
            return messageSender.sendMessageFromMessageObject(message, messageContent, embedData)
        }
        if (message == null && gameThread != null) {
            val (messageContent, embedData) =
                contentBuilder.createGameMessage(client, game, scenario, play, timeoutCalled, includePings).first
            return messageSender.sendMessageFromTextChannelObject(gameThread, messageContent, embedData)
        }
        throw GameMessageFailedException(game.gameId)
    }

    suspend fun sendGameMessageToBothCoachesAsDirectMessage(
        client: Kord,
        game: Game,
        scenario: Scenario,
    ): List<Message?> {
        val gameMessage = contentBuilder.createGameMessage(client, game, scenario, null, false)
        val (messageContent, embedData) = gameMessage.first
        val homeCoaches = game.homeCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        val awayCoaches = game.awayCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        return messageSender.sendPrivateMessage(homeCoaches + awayCoaches, embedData, messageContent)
    }

    suspend fun sendRequestForDefensiveNumber(
        client: Kord,
        game: Game,
        scenario: Scenario,
        play: Play?,
        previousMessage: Message? = null,
    ): List<Message?> {
        var defensiveCoaches: List<User?> = emptyList()
        return try {
            val numberRequestMessage =
                systemUtils.retry(
                    retries = DEFENSIVE_NUMBER_REQUEST_RETRIES,
                    initialDelay = DISCORD_POST_INITIAL_DELAY_MS,
                    maxDelay = DISCORD_POST_MAX_DELAY_MS,
                ) {
                    val gameMessage = contentBuilder.createGameMessage(client, game, scenario, play, false)
                    val (messageContent, embedData) = gameMessage.first
                    defensiveCoaches = gameMessage.second

                    val result = messageSender.sendPrivateMessage(defensiveCoaches, embedData, messageContent, previousMessage)
                    if (result.none { it != null }) {
                        throw DefensiveNumberRequestFailedException(game.gameId)
                    }
                    result
                }

            if (numberRequestMessage.none { it != null }) {
                throw DefensiveNumberRequestFailedException(game.gameId)
            }

            if (!gameClient.updateRequestMessageId(game.gameId, numberRequestMessage)) {
                Logger.warn("Failed to update the defensive number request message ID for game ${game.gameId}")
            }
            gameClient.updateLastMessageTimestamp(game.gameId)
            logDeliveredDefensiveNumberRequest(game, play, numberRequestMessage, defensiveCoaches)

            numberRequestMessage
        } catch (e: Exception) {
            Logger.error("Failed to send number request message: ${e.message}")
            previousMessage?.let {
                messageSender.sendMessageFromMessageObject(
                    it,
                    "${gameDescriptionUtils.joinMentions(defensiveCoaches)} ${Error.FAILED_TO_SEND_NUMBER_REQUEST_MESSAGE.message}",
                    null,
                )
            }
            throw DefensiveNumberRequestFailedException(game.gameId)
        }
    }

    private suspend fun logDeliveredDefensiveNumberRequest(
        game: Game,
        play: Play?,
        numberRequestMessage: List<Message?>,
        defensiveCoaches: List<User?>,
    ) {
        numberRequestMessage.forEach { message ->
            Logger.info(
                "Delivered request message",
                kv("message_type", MessageType.PRIVATE_MESSAGE),
                kv("game_id", game.gameId),
                kv("play_id", play?.playId ?: 0),
                kv("message_id", message?.id?.value ?: 0.toULong()),
                kv("message_location", defensiveCoaches.mapNotNull { it?.id?.value?.toString() }.joinToString(", ")),
            )
        }
    }

    suspend fun sendRequestForOffensiveNumber(
        client: Kord,
        game: Game,
        play: Play?,
        timeoutCalled: Boolean,
        previousMessage: Message? = null,
    ): Message {
        val gameThread = resolveOffensiveNumberThread(client, game, previousMessage)

        return try {
            val numberRequestMessage =
                systemUtils.retry(
                    retries = OFFENSIVE_NUMBER_REQUEST_RETRIES,
                    initialDelay = OFFENSIVE_NUMBER_REQUEST_INITIAL_DELAY_MS,
                    maxDelay = OFFENSIVE_NUMBER_REQUEST_MAX_DELAY_MS,
                ) {
                    sendGameMessage(
                        client,
                        game,
                        Scenario.NORMAL_NUMBER_REQUEST,
                        null,
                        null,
                        gameThread,
                        timeoutCalled,
                    )
                }

            if (!gameClient.updateRequestMessageId(game.gameId, listOf(numberRequestMessage))) {
                Logger.warn("Failed to update the offensive number request message ID for game ${game.gameId}")
            }
            gameClient.updateLastMessageTimestamp(game.gameId)
            logDeliveredOffensiveNumberRequest(game, play, numberRequestMessage)
            numberRequestMessage
        } catch (e: Exception) {
            recoverFromOffensiveNumberRequestFailure(client, game, gameThread, previousMessage, e)
            throw OffensiveNumberRequestFailedException(game.gameId)
        }
    }

    private suspend fun recoverFromOffensiveNumberRequestFailure(
        client: Kord,
        game: Game,
        gameThread: TextChannelThread,
        previousMessage: Message?,
        cause: Exception,
    ) {
        Logger.error("Failed to send number request message after retrying: ${cause.message}")
        gameClient.resetDelayOfGameTimer(game.gameId)
        notifyBothTeamsOfFailedOffensiveNumberPost(client, game, gameThread)
        previousMessage?.let {
            messageSender.sendMessageFromMessageObject(
                it,
                Error.FAILED_TO_SEND_NUMBER_REQUEST_MESSAGE.message,
                null,
            )
        }
    }

    private suspend fun resolveOffensiveNumberThread(
        client: Kord,
        game: Game,
        previousMessage: Message?,
    ): TextChannelThread {
        val gameThread =
            when {
                game.homePlatform == Platform.DISCORD -> client.getChannel(Snowflake(game.homePlatformId.toString())) as? TextChannelThread
                game.awayPlatform == Platform.DISCORD -> client.getChannel(Snowflake(game.awayPlatformId.toString())) as? TextChannelThread
                else -> null
            }
        if (gameThread == null) {
            previousMessage?.let { messageSender.sendMessageFromMessageObject(it, Error.INVALID_GAME_THREAD.message, null) }
            throw InvalidGameThreadException(game.gameId)
        }
        return gameThread
    }

    private suspend fun logDeliveredOffensiveNumberRequest(
        game: Game,
        play: Play?,
        numberRequestMessage: Message,
    ) {
        Logger.info(
            "Delivered request message",
            kv("message_type", MessageType.GAME_THREAD),
            kv("game_id", game.gameId),
            kv("play_id", play?.playId ?: 0),
            kv("message_id", numberRequestMessage.id.value),
            kv("message_location", numberRequestMessage.getJumpUrl()),
        )
    }

    suspend fun buildCoachPingMentions(
        client: Kord,
        game: Game,
    ): String = gameDescriptionUtils.joinMentions(fetchAllCoaches(client, game))

    private suspend fun notifyBothTeamsOfFailedOffensiveNumberPost(
        client: Kord,
        game: Game,
        gameThread: TextChannelThread,
    ) {
        val coaches = fetchAllCoaches(client, game)
        val mentions = gameDescriptionUtils.joinMentions(coaches)

        postOffensiveNumberFailureNoticeToThread(gameThread, mentions)
        messageSender.sendPrivateMessage(coaches, null, Error.OFFENSIVE_NUMBER_POST_FAILED.message)
        commissionerNotificationHandler.notifyCommissionersOfFailedOffensiveNumberPost(client, game)
    }

    private suspend fun fetchAllCoaches(
        client: Kord,
        game: Game,
    ): List<User?> {
        val homeCoaches = game.homeCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        val awayCoaches = game.awayCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        return homeCoaches + awayCoaches
    }

    private suspend fun postOffensiveNumberFailureNoticeToThread(
        gameThread: TextChannelThread,
        mentions: String,
    ) {
        try {
            messageSender.sendMessageFromTextChannelObject(
                gameThread,
                "$mentions ${Error.OFFENSIVE_NUMBER_POST_FAILED.message}",
                null,
            )
        } catch (e: Exception) {
            Logger.error("Failed to post offensive number failure notice in game thread: ${e.message}")
        }
    }

    suspend fun sendNumberConfirmationMessage(
        game: Game,
        number: Int,
        timeoutCalled: Boolean,
        message: Message?,
    ): Message {
        return messageSender.sendMessageFromMessageObject(message, buildNumberConfirmationContent(game, number, timeoutCalled), null)
    }

    private fun buildNumberConfirmationContent(
        game: Game,
        number: Int,
        timeoutCalled: Boolean,
    ): String {
        val baseMessage = Info.SUCCESSFUL_NUMBER_SUBMISSION.message.format(number)
        return if (!timeoutCalled) {
            baseMessage
        } else if ((game.possession == TeamSide.HOME && game.awayTimeouts == 0) ||
            (game.possession == TeamSide.AWAY && game.homeTimeouts == 0)
        ) {
            "$baseMessage. You have no timeouts remaining so not calling timeout."
        } else {
            "$baseMessage. Attempting to call a timeout."
        }
    }

    suspend fun sendPlayOutcomeMessage(
        client: Kord,
        game: Game,
        playOutcome: Play,
        message: Message?,
        animationPath: String? = null,
        pingContent: String = "",
    ): Message {
        val scenario = resolvePlayOutcomeScenario(game, playOutcome)
        var scorebugPath: String? = null
        return try {
            if (message == null || (animationPath == null && pingContent.isBlank())) {
                retryPlayOutcomePost { sendGameMessage(client, game, scenario, playOutcome, message, null, false, includePings = false) }
            } else {
                val (content, embedData) = buildPlayOutcomeContent(client, game, scenario, playOutcome, pingContent)
                scorebugPath = embedData?.image?.value?.url?.value
                sendPlayOutcomeWithOptionalAnimation(message, content, animationPath, embedData, playOutcome)
            }
        } finally {
            animationPath?.let { messageSender.discardAnimation(it) }
            scorebugPath?.let { messageSender.discardAnimation(it) }
        }
    }

    private fun resolvePlayOutcomeScenario(
        game: Game,
        playOutcome: Play,
    ): Scenario =
        if (playOutcome.actualResult == ActualResult.TOUCHDOWN) {
            Scenario.TOUCHDOWN
        } else {
            playOutcome.result ?: throw MissingPlayResultException(game.gameId)
        }

    private suspend fun buildPlayOutcomeContent(
        client: Kord,
        game: Game,
        scenario: Scenario,
        playOutcome: Play,
        pingContent: String,
    ): Pair<String, EmbedData?> {
        val (messageContent, embedData) =
            contentBuilder.createGameMessage(
                client,
                game,
                scenario,
                playOutcome,
                false,
                includePings = false,
            ).first
        val content = listOf(pingContent, messageContent).filter { it.isNotBlank() }.joinToString("\n")
        return content to embedData
    }

    private suspend fun sendPlayOutcomeWithOptionalAnimation(
        message: Message,
        content: String,
        animationPath: String?,
        embedData: EmbedData?,
        playOutcome: Play,
    ): Message {
        if (animationPath == null) {
            return retryPlayOutcomePost { messageSender.sendMessageFromMessageObject(message, content, embedData) }
        }
        return try {
            systemUtils.retry(retries = ANIMATED_POST_RETRIES, initialDelay = ANIMATED_POST_INITIAL_DELAY_MS) {
                messageSender.sendMessageWithAnimation(message, content, animationPath, embedData)
            }
        } catch (e: Exception) {
            Logger.error("Posting play ${playOutcome.playId} without its animation after the combined message failed: ${e.message}", e)
            retryPlayOutcomePost { messageSender.sendMessageFromMessageObject(message, content, embedData) }
        }
    }

    private suspend fun retryPlayOutcomePost(post: suspend () -> Message): Message =
        systemUtils.retry(
            retries = PLAY_OUTCOME_POST_RETRIES,
            initialDelay = DISCORD_POST_INITIAL_DELAY_MS,
            maxDelay = DISCORD_POST_MAX_DELAY_MS,
            block = post,
        )

    suspend fun sendEndOfGameMessages(
        client: Kord,
        game: Game,
        message: Message,
    ) {
        sendGameMessage(
            client,
            game,
            Scenario.GAME_OVER,
            null,
            message,
            null,
            false,
        )

        if (game.gameType != GameType.SCRIMMAGE) {
            scorePoster.postGameScore(client, game, message)
        }
    }

    suspend fun sendRedZoneMessage(
        game: Game,
        redZoneChannel: MessageChannel,
        messageContent: String,
        message: Message?,
        animationPath: String? = null,
    ): Message {
        val scorebug =
            scorebugClient.getScorebugByGameId(game.gameId)
                ?: return messageSender.sendMessageFromChannelObject(
                    redZoneChannel,
                    messageContent + message?.getJumpUrl(),
                    null,
                    animationPath,
                )
        val embedData =
            gameDescriptionUtils.getScorebugEmbed(scorebug, game, message?.getJumpUrl())
                ?: return messageSender.sendMessageFromChannelObject(
                    redZoneChannel,
                    messageContent + message?.getJumpUrl(),
                    null,
                    animationPath,
                )

        return messageSender.sendMessageFromChannelObject(redZoneChannel, messageContent, embedData, animationPath)
    }
}
