package com.fcfb.discord.refbot.commands.user

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.PlayClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.handlers.game.GameHandler
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction

class PingCommand(
    private val gameClient: GameClient,
    private val playClient: PlayClient,
    private val gameHandler: GameHandler,
) : Command {
    override val name = "ping"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Resend the game message",
        )
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        Logger.info(
            "${interaction.user.username} is pinging a game in channel ${interaction.channelId.value}",
        )
        val response = interaction.deferPublicResponse()

        val apiResponse = gameClient.getGameByPlatformId(interaction.channelId.value.toString())
        if (apiResponse.keys.firstOrNull() == null) {
            response.respond { this.content = apiResponse.values.firstOrNull() ?: "Could not determine error" }
            return
        }
        val game = apiResponse.keys.firstOrNull()

        if (game != null) {
            val currentPlayApiResponse = playClient.getCurrentPlay(game.gameId)
            val currentPlay = currentPlayApiResponse.keys.firstOrNull()
            gameHandler.sendGamePing(interaction.kord, game, currentPlay)
            response.respond { this.content = "Ping successful!" }
            Logger.info("${interaction.user.username} successfully pinged a game in channel ${interaction.channelId.value}")
        } else {
            response.respond { this.content = "Ping failed!" }
            Logger.error("${interaction.user.username} failed to ping a game in channel ${interaction.channelId.value}")
        }
    }
}
