package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction

class GameInfoCommand(
    private val gameClient: GameClient,
    private val gameDescriptionUtils: GameDescriptionUtils,
) : Command {
    override val name = "game_info"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Get general game information",
        )
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        Logger.info(
            "${interaction.user.username} is getting game information in channel ${interaction.channelId.value}",
        )
        val response = interaction.deferPublicResponse()

        val apiResponse = gameClient.getGameByPlatformId(interaction.channelId.value.toString())
        if (apiResponse.keys.firstOrNull() == null) {
            response.respond { this.content = apiResponse.values.firstOrNull() ?: "Could not determine error" }
            return
        }
        val game = apiResponse.keys.firstOrNull()

        if (game != null) {
            val messageContent = getGameInformation(game)
            response.respond { this.content = messageContent }
            Logger.info(
                "${interaction.user.username} successfully grabbed game information for a game in channel ${interaction.channelId.value}",
            )
        } else {
            response.respond { this.content = "Game information command failed!" }
            Logger.error("${interaction.user.username} failed to get game information for a game in channel ${interaction.channelId.value}")
        }
    }

    private fun getGameInformation(game: Game): String {
        val waitingOn = if (game.waitingOn == TeamSide.HOME) game.homeTeam else game.awayTeam
        val possession = if (game.possession == TeamSide.HOME) game.homeTeam else game.awayTeam
        val coinTossWinner = if (game.coinTossWinner == TeamSide.HOME) game.homeTeam else game.awayTeam
        var messageContent = "**${game.homeTeam} vs ${game.awayTeam}**\n"
        messageContent += "**Game Type**: ${game.gameType?.description}\n"
        messageContent += "**Game Status**: ${game.gameStatus?.description}\n"
        if (game.season != null) {
            messageContent += "**Season**: ${game.season}\n"
        }
        if (game.week != null) {
            messageContent += "**Week**: ${game.week}\n"
        }
        messageContent += "**Subdivision**: ${game.subdivision}\n"
        if (game.tvChannel != null) {
            messageContent += "**TV Channel**: ${game.tvChannel}\n"
        }
        val kickoffLine = gameDescriptionUtils.formatKickoff(game)
        if (kickoffLine != null) {
            messageContent += "$kickoffLine\n"
        }
        val weatherLine = gameDescriptionUtils.formatWeather(game)
        if (weatherLine != null) {
            messageContent += "$weatherLine\n"
        }
        if (game.startTime != null) {
            messageContent += "**Start Time**: ${game.startTime}\n"
        }
        if (game.location != null) {
            messageContent += "**Location**: ${game.location}\n"
        }
        messageContent += "**Possession**: ${possession}\n"
        messageContent += "**Waiting On**: ${waitingOn}\n"
        messageContent += "**Coin Toss Winner**: ${coinTossWinner}\n"
        messageContent += "**Coin Toss Choice**: ${game.coinTossChoice?.description}\n"
        messageContent += "**Game Timer**: ${game.gameTimer}\n"
        messageContent += "**Game ID**: ${game.gameId}\n"
        messageContent += "**Request Message ID**: ${game.requestMessageId}\n"
        messageContent += "**${game.homeTeam} Offensive Playbook**: ${game.homeOffensivePlaybook?.description}\n"
        messageContent += "**${game.homeTeam} Defensive Playbook**: ${game.homeDefensivePlaybook?.description}\n"
        messageContent += "**${game.awayTeam} Offensive Playbook**: ${game.awayOffensivePlaybook?.description}\n"
        messageContent += "**${game.awayTeam} Defensive Playbook**: ${game.awayDefensivePlaybook?.description}\n"
        return messageContent
    }
}
