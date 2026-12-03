package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.config.DiscordProperties
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.createMessage
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.respondPublic
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.interaction.integer
import dev.kord.rest.builder.interaction.string
import dev.kord.rest.builder.message.addFile
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

abstract class ChartCommand(
    protected val chartClient: ChartClient,
    protected val gameClient: GameClient,
    protected val discordProperties: DiscordProperties,
) : Command {
    abstract val commandDescription: String
    abstract val chartLabel: String
    abstract val chartFilePrefix: String

    abstract suspend fun fetchCharts(
        gameId: Int?,
        firstTeam: String?,
        secondTeam: String?,
        season: Int?,
    ): List<ByteArray>?

    companion object {
        const val GAME_ID_OPTION = "game_id"
        const val GAME_ID_DESCRIPTION = "Game ID (optional if using team names)"

        const val FIRST_TEAM_OPTION = "first_team"
        const val FIRST_TEAM_DESCRIPTION = "First team name (required if no game ID)"

        const val SECOND_TEAM_OPTION = "second_team"
        const val SECOND_TEAM_DESCRIPTION = "Second team name (required if no game ID)"

        const val SEASON_OPTION = "season"
        const val SEASON_DESCRIPTION = "Season number (required if using team names)"
    }

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            commandDescription,
        ) {
            integer(GAME_ID_OPTION, GAME_ID_DESCRIPTION) {
                required = false
            }

            string(FIRST_TEAM_OPTION, FIRST_TEAM_DESCRIPTION) {
                required = false
            }

            string(SECOND_TEAM_OPTION, SECOND_TEAM_DESCRIPTION) {
                required = false
            }

            integer(SEASON_OPTION, SEASON_DESCRIPTION) {
                required = false
            }
        }
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        try {
            val gameId = interaction.command.integers[GAME_ID_OPTION]?.toInt()
            val firstTeam = interaction.command.strings[FIRST_TEAM_OPTION]
            val secondTeam = interaction.command.strings[SECOND_TEAM_OPTION]
            val season = interaction.command.integers[SEASON_OPTION]?.toInt()

            val channel = interaction.channel
            val gameResponse = gameClient.getGameByPlatformId(channel.id.value.toString())
            val game = gameResponse.keys.firstOrNull()
            val detectedGameId =
                if (game != null) {
                    game.gameId
                } else {
                    null
                }

            val finalGameId =
                if (gameId == null && firstTeam == null && secondTeam == null && season == null) {
                    if (detectedGameId != null) {
                        detectedGameId
                    } else {
                        interaction.respondEphemeral {
                            content = "**Error**: You must provide either a game ID OR all three team parameters " +
                                "(home team, away team, and season). If you're in a game thread, the game ID will be auto-detected."
                        }
                        return
                    }
                } else {
                    gameId
                }

            if (finalGameId == null &&
                (firstTeam == null || secondTeam == null || season == null)
            ) {
                interaction.respondEphemeral {
                    content = "**Error**: You must provide either a game ID OR all three team parameters " +
                        "(home team, away team, and season)."
                }
                return
            }

            if (finalGameId != null && (firstTeam != null || secondTeam != null || season != null)) {
                interaction.respondEphemeral {
                    content = "**Error**: Please provide either a game ID OR team parameters, not both."
                }
                return
            }

            val chartDataList = fetchCharts(finalGameId, firstTeam, secondTeam, season)

            if (chartDataList == null || chartDataList.isEmpty()) {
                interaction.respondEphemeral {
                    content = "**Error**: Failed to retrieve $chartLabel. Please check your parameters and try again."
                }
                return
            }

            chartDataList.forEachIndexed { index, chartData ->
                val chartUrl = saveChartToFile(chartData, "${chartFilePrefix}_${index + 1}", finalGameId ?: 0)

                val gameInfo = resolveGameInfo(finalGameId, firstTeam, secondTeam, season)

                if (index == 0) {
                    interaction.respondPublic {
                        addFile(Paths.get(chartUrl))
                        content = gameInfo
                    }
                } else {
                    interaction.channel.createMessage {
                        addFile(Paths.get(chartUrl))
                        content = gameInfo
                    }
                }
            }
        } catch (e: Exception) {
            Logger.error("Error in ${this::class.simpleName}: ${e.message}", e)
            interaction.respondEphemeral {
                content = "**Error**: An unexpected error occurred while retrieving the $chartLabel."
            }
        }
    }

    private suspend fun resolveGameInfo(
        finalGameId: Int?,
        firstTeam: String?,
        secondTeam: String?,
        season: Int?,
    ): String {
        if (finalGameId == null) {
            return "Teams: $firstTeam vs $secondTeam (Season $season)"
        }
        return try {
            val gameResponse = gameClient.getGameByGameId("$finalGameId")
            val game = gameResponse.keys.firstOrNull()
            if (game != null) {
                "https://discord.com/channels/${discordProperties.guildId}/${game.homePlatformId}"
            } else {
                "Game ID: $finalGameId"
            }
        } catch (e: Exception) {
            Logger.error("Failed to get game info for linking: ${e.message}", e)
            "Game ID: $finalGameId"
        }
    }

    private fun saveChartToFile(
        chartData: ByteArray,
        chartType: String,
        gameId: Int,
    ): String {
        val fileName =
            if (gameId > 0) {
                "images/${gameId}_$chartType.png"
            } else {
                "images/${chartType}_${System.currentTimeMillis()}.png"
            }

        val file = File(fileName)
        try {
            val imagesDir = File("images")
            if (!imagesDir.exists()) {
                if (imagesDir.mkdirs()) {
                    Logger.info("Created images directory: ${imagesDir.absolutePath}")
                } else {
                    Logger.info("Failed to create images directory.")
                }
            }
            Files.write(file.toPath(), chartData, StandardOpenOption.CREATE)
        } catch (e: Exception) {
            Logger.error("Failed to write chart image: ${e.stackTraceToString()}")
        }
        return file.path
    }
}
