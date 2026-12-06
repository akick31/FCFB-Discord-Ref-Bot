package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.handlers.system.FileHandler
import com.fcfb.discord.refbot.model.config.DiscordProperties
import com.fcfb.discord.refbot.utils.system.Logger

class ScoreChartCommand(
    chartClient: ChartClient,
    gameClient: GameClient,
    discordProperties: DiscordProperties,
    fileHandler: FileHandler,
) : ChartCommand(chartClient, gameClient, discordProperties, fileHandler) {
    override val name = "score_chart"

    override val commandDescription = "Get score chart for a game"

    override val chartLabel = "score chart"

    override val chartFilePrefix = "score_chart"

    override suspend fun fetchCharts(
        gameId: Int?,
        firstTeam: String?,
        secondTeam: String?,
        season: Int?,
    ): List<ByteArray>? {
        if (gameId != null) {
            Logger.info("Getting score chart for game ID: $gameId")
            val singleChart = chartClient.getScoreChartByGameId(gameId)
            return if (singleChart != null) listOf(singleChart) else null
        }
        Logger.info("Getting score chart for $firstTeam vs $secondTeam in season $season")
        return chartClient.getScoreChartByTeams(firstTeam!!, secondTeam!!, season!!)
    }
}
