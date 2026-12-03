package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.Thread.sleep

class RestartGameCommand(
    private val gameClient: GameClient,
) : Command {
    override val name = "restart_game"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Restart the game in this channel",
        )
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        Logger.info(
            "${interaction.user.username} is restarting a game at channel ${interaction.channelId.value}",
        )
        val response = interaction.deferPublicResponse()

        val apiResponse = gameClient.restartGame(interaction.channelId.value)
        if (apiResponse.keys.firstOrNull() == null) {
            response.respond { this.content = apiResponse.values.firstOrNull() ?: "Could not determine error" }
            return
        }
        val restartedGame = apiResponse.keys.firstOrNull()
        if (restartedGame != null) {
            response.respond { this.content = "Restart game successful" }
            withContext(Dispatchers.IO) {
                sleep(5000)
            }
            interaction.channel.delete()
            Logger.info("${interaction.user.username} successfully restarted a game at channel ${interaction.channelId.value}")
        } else {
            response.respond { this.content = "Restart game failed!" }
            Logger.error("${interaction.user.username} failed to restarted a game at channel ${interaction.channelId.value}")
        }
    }
}
