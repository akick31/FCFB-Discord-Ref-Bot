package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.handlers.system.FileHandler
import com.fcfb.discord.refbot.model.config.DiscordProperties
import com.fcfb.discord.refbot.utils.system.Logger

class WinProbabilityCommand(
    chartClient: ChartClient,
    gameClient: GameClient,
    discordProperties: DiscordProperties,
    fileHandler: FileHandler,
) : ChartCommand(chartClient, gameClient, discordProperties, fileHandler) {
    override val name = "win_probability"

    override val commandDescription = "Get win probability chart for a game"

    override val chartLabel = "win probability chart"

    override val chartFilePrefix = "win_probability"

    override suspend fun fetchCharts(
        gameId: Int?,
        firstTeam: String?,
        secondTeam: String?,
        season: Int?,
    ): List<ByteArray>? {
        if (gameId != null) {
            Logger.info("Getting win probability chart for game ID: $gameId")
            val singleChart = chartClient.getWinProbabilityChartByGameId(gameId)
            return if (singleChart != null) listOf(singleChart) else null
        }
        Logger.info("Getting win probability chart for $firstTeam vs $secondTeam in season $season")
        return chartClient.getWinProbabilityChartByTeams(firstTeam!!, secondTeam!!, season!!)
    }
}
