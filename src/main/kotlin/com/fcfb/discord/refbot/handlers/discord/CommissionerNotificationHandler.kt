package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.utils.system.Properties
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.channel.MessageChannel

class CommissionerNotificationHandler(
    private val properties: Properties,
    private val messageSender: DiscordMessageSender,
) {
    suspend fun sendNotificationToCommissioners(
        client: Kord,
        messageContent: String,
    ): Message {
        val channelId = properties.getDiscordProperties().notificationChannelId
        val channel =
            client.getChannel(
                Snowflake(
                    channelId,
                ),
            ) as MessageChannel

        return messageSender.sendMessageFromChannelObject(channel, messageContent, null)
    }

    suspend fun notifyCommissionersOfFailedOffensiveNumberPost(
        client: Kord,
        game: Game,
    ) {
        sendNotificationToCommissioners(
            client,
            "Game ${game.gameId}: failed to post the offensive number after retrying for several minutes. " +
                "No delay of game has been assessed and both teams have been notified.",
        )
    }
}
