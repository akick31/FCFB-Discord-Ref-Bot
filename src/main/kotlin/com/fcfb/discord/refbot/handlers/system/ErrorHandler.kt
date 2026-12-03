package com.fcfb.discord.refbot.handlers.system

import com.fcfb.discord.refbot.handlers.discord.DiscordMessageSender
import com.fcfb.discord.refbot.model.enums.message.Error
import dev.kord.core.entity.Message

class ErrorHandler(
    private val messageSender: DiscordMessageSender,
) {
    internal suspend fun waitingOnUserError(message: Message) = sendError(message, Error.WAITING_FOR_NUMBER_IN_DMS.message)

    internal suspend fun notWaitingForUserError(message: Message) = sendError(message, Error.NOT_WAITING_FOR_USER.message)

    internal suspend fun noGameFoundError(message: Message) = sendError(message, Error.NO_GAME_FOUND.message)

    internal suspend fun invalidGameThread(message: Message) = sendError(message, Error.INVALID_GAME_THREAD.message)

    internal suspend fun invalidOffensiveNumberSubmission(message: Message) = sendError(message, Error.INVALID_OFFENSIVE_SUBMISSION.message)

    internal suspend fun invalidDefensiveNumberSubmission(message: Message) = sendError(message, Error.INVALID_DEFENSIVE_SUBMISSION.message)

    internal suspend fun invalidOffensiveSubmitter(message: Message) = sendError(message, Error.INVALID_OFFENSIVE_SUBMITTER.message)

    internal suspend fun invalidDefensiveSubmitter(message: Message) = sendError(message, Error.INVALID_DEFENSIVE_SUBMITTER.message)

    internal suspend fun invalidPlayCall(message: Message) = sendError(message, Error.INVALID_PLAY.message)

    internal suspend fun invalidPointAfterPlayCall(message: Message) = sendError(message, Error.INVALID_POINT_AFTER_PLAY.message)

    internal suspend fun waitingForCoinTossError(message: Message) = sendError(message, Error.WAITING_FOR_COIN_TOSS.message)

    internal suspend fun invalidCoinToss(message: Message) = sendError(message, Error.INVALID_COIN_TOSS.message)

    internal suspend fun invalidCoinTossWinner(message: Message) = sendError(message, Error.INVALID_COIN_TOSS_WINNER.message)

    internal suspend fun invalidCoinTossChoice(message: Message) = sendError(message, Error.INVALID_COIN_TOSS_CHOICE.message)

    internal suspend fun waitingOnCoinTossChoiceError(message: Message) = sendError(message, Error.WAITING_FOR_COIN_TOSS_CHOICE.message)

    internal suspend fun multipleNumbersFoundError(message: Message) = sendError(message, Error.MULTIPLE_NUMBERS_FOUND.message)

    internal suspend fun invalidNumberError(message: Message) = sendError(message, Error.INVALID_NUMBER.message)

    internal suspend fun invalidDefensiveSubmissionLocation(message: Message) =
        sendError(message, Error.INVALID_DEFENSIVE_SUBMISSION_LOCATION.message)

    internal suspend fun customErrorMessage(
        message: Message,
        error: String,
    ) = sendError(message, error)

    private suspend fun sendError(
        message: Message,
        error: String,
    ) {
        messageSender.sendMessageFromMessageObject(message, error, null)
    }
}
