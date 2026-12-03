package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.enums.game.GameType
import com.fcfb.discord.refbot.model.enums.game.TVChannel
import com.fcfb.discord.refbot.model.enums.team.Subdivision
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.interaction.string

class StartGameCommand(
    private val gameClient: GameClient,
) : Command {
    override val name = "start_game"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Start a new game",
        ) {
            string("subdivision", "Subdivision") {
                required = true
                mutableListOf(
                    choice("FCFB", "FCFB"),
                    choice("FBS", "FBS"),
                    choice("FCS", "FCS"),
                )
            }
            string("home_team", "Home Team") {
                required = true
            }
            string("away_team", "Away Team") {
                required = true
            }
            string("tv_channel", "TV Channel") {
                required = true
                mutableListOf(
                    choice("ABC", "ABC"),
                    choice("CBS", "CBS"),
                    choice("ESPN", "ESPN"),
                    choice("ESPN2", "ESPN2"),
                    choice("FOX", "FOX"),
                    choice("FS1", "FS1"),
                    choice("FS2", "FS2"),
                    choice("NBC", "NBC"),
                    choice("ACC Network", "ACC Network"),
                    choice("Big Ten Network", "Big Ten Network"),
                    choice("CBS Sports Network", "CBS Sports Network"),
                    choice("The CW", "The CW"),
                    choice("ESPNU", "ESPNU"),
                    choice("ESPN+", "ESPN+"),
                    choice("SEC Network", "SEC Network"),
                    choice("TNT", "TNT"),
                    choice("PAC-12 Network", "PAC-12 Network"),
                    choice("Peacock", "Peacock"),
                    choice("ESPNEWS", "ESPNEWS"),
                )
            }
            string("game_type", "Game Type") {
                required = true
                mutableListOf(
                    choice("Out of Conference", "Out of Conference"),
                    choice("Conference Game", "Conference Game"),
                    choice("Conference Championship", "Conference Championship"),
                    choice("Bowl Game", "Bowl Game"),
                    choice("Playoff Game", "Playoff Game"),
                    choice("National Championship", "National Championship"),
                    choice("Scrimmage", "Scrimmage"),
                )
            }
        }
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        val command = interaction.command
        Logger.info(
            "${interaction.user.username} is starting a game between ${command.options["home_team"]!!.value}" +
                " and ${command.options["away_team"]!!.value}",
        )
        val response = interaction.deferPublicResponse()

        val subdivisionString = command.options["subdivision"]!!.value.toString()
        val subdivision =
            when (subdivisionString) {
                "FCFB" -> {
                    Subdivision.FCFB
                }
                "FBS" -> {
                    Subdivision.FBS
                }
                "FCS" -> {
                    Subdivision.FCS
                }
                else -> {
                    Subdivision.FCFB
                }
            }
        val homeTeam = command.options["home_team"]!!.value.toString()
        val awayTeam = command.options["away_team"]!!.value.toString()
        val tvChannelString = command.options["tv_channel"]!!.value.toString()
        val tvChannel =
            when (tvChannelString) {
                "ABC" -> {
                    TVChannel.ABC
                }
                "CBS" -> {
                    TVChannel.CBS
                }
                "ESPN" -> {
                    TVChannel.ESPN
                }
                "ESPN2" -> {
                    TVChannel.ESPN2
                }
                "FOX" -> {
                    TVChannel.FOX
                }
                "FS1" -> {
                    TVChannel.FS1
                }
                "FS2" -> {
                    TVChannel.FS2
                }
                "NBC" -> {
                    TVChannel.NBC
                }
                "ACC Network" -> {
                    TVChannel.ACC_NETWORK
                }
                "Big Ten Network" -> {
                    TVChannel.BIG_TEN_NETWORK
                }
                "CBS Sports Network" -> {
                    TVChannel.CBS_SPORTS_NETWORK
                }
                "The CW" -> {
                    TVChannel.THE_CW
                }
                "ESPNU" -> {
                    TVChannel.ESPNU
                }
                "ESPN+" -> {
                    TVChannel.ESPN_PLUS
                }
                "SEC Network" -> {
                    TVChannel.SEC_NETWORK
                }
                "TNT" -> {
                    TVChannel.TNT
                }
                "PAC-12 Network" -> {
                    TVChannel.PAC_12_NETWORK
                }
                "Peacock" -> {
                    TVChannel.PEACOCK
                }
                "ESPNEWS" -> {
                    TVChannel.ESPNEWS
                }
                else -> null
            }
        val gameTypeString = command.options["game_type"]!!.value.toString()
        val gameType =
            when (gameTypeString) {
                "Out of Conference" -> {
                    GameType.OUT_OF_CONFERENCE
                }
                "Conference Game" -> {
                    GameType.CONFERENCE_GAME
                }
                "Conference Championship" -> {
                    GameType.CONFERENCE_CHAMPIONSHIP
                }
                "Bowl Game" -> {
                    GameType.BOWL
                }
                "Playoff Game" -> {
                    GameType.PLAYOFFS
                }
                "National Championship" -> {
                    GameType.NATIONAL_CHAMPIONSHIP
                }
                "Scrimmage" -> {
                    GameType.SCRIMMAGE
                }
                else -> GameType.SCRIMMAGE
            }

        val apiResponse = gameClient.startGame(subdivision, homeTeam, awayTeam, tvChannel, gameType)
        if (apiResponse.keys.firstOrNull() == null) {
            response.respond { this.content = apiResponse.values.firstOrNull() ?: "Could not determine error" }
            return
        }
        val startedGame = apiResponse.keys.firstOrNull()
        if (startedGame == null) {
            response.respond { this.content = "Start game failed!" }
            Logger.error("${interaction.user.username} failed to start a game between $homeTeam and $awayTeam")
        } else {
            response.respond { this.content = "Started game between $homeTeam and $awayTeam" }
            Logger.info("${interaction.user.username} successfully started a game between $homeTeam and $awayTeam")
        }
    }
}
