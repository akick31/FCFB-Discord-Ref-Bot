package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.handlers.system.FileHandler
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
import kotlinx.coroutines.CancellationException
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths
import java.nio.file.StandardOpenOption
import java.util.UUID

abstract class ChartCommand(
    protected val chartClient: ChartClient,
    protected val gameClient: GameClient,
    protected val discordProperties: DiscordProperties,
    private val fileHandler: FileHandler,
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

        val IMAGES_DIRECTORY = File("images")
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

            val chartFiles =
                chartDataList.mapIndexed { index, chartData ->
                    saveChartToFile(chartData, "${chartFilePrefix}_${index + 1}", finalGameId ?: 0)
                }
            if (chartFiles.any { it == null }) {
                chartFiles.filterNotNull().forEach { fileHandler.deleteFile(it) }
                interaction.respondEphemeral {
                    content = "**Error**: Failed to save $chartLabel. Please try again."
                }
                return
            }
            val savedCharts = chartFiles.filterNotNull()
            val gameInfo = resolveGameInfo(finalGameId, firstTeam, secondTeam, season)
            try {
                savedCharts.forEachIndexed { index, chartUrl ->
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
            } finally {
                savedCharts.forEach { fileHandler.deleteFile(it) }
            }
        } catch (e: CancellationException) {
            throw e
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
            if (game == null) {
                "Game ID: $finalGameId"
            } else if (game.homePlatformId != null) {
                "Game ID: $finalGameId\n" +
                    "Game Details: https://discord.com/channels/${discordProperties.guildId}/${game.homePlatformId}"
            } else {
                "Game ID: $finalGameId"
            }
        } catch (e: Exception) {
            Logger.error("Failed to get game info for linking: ${e.message}", e)
            "Game ID: $finalGameId"
        }
    }

    internal fun saveChartToFile(
        chartData: ByteArray,
        chartType: String,
        gameId: Int,
        imagesDir: File = IMAGES_DIRECTORY,
    ): String? {
        val fileName =
            if (gameId > 0) {
                "${gameId}_${chartType}_${UUID.randomUUID()}.png"
            } else {
                "${chartType}_${UUID.randomUUID()}.png"
            }

        val file = File(imagesDir, fileName)
        return try {
            if (!imagesDir.exists() && !imagesDir.mkdirs()) {
                Logger.error("Failed to create images directory: ${imagesDir.absolutePath}")
                return null
            }
            Files.write(file.toPath(), chartData, StandardOpenOption.CREATE)
            file.path
        } catch (e: Exception) {
            Logger.error("Failed to write chart image to ${file.path}: ${e.message}", e)
            null
        }
    }
}
