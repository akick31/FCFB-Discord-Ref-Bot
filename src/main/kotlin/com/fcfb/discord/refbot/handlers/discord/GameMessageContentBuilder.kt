package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.GameWriteupClient
import com.fcfb.discord.refbot.api.game.ScorebugClient
import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.exception.CouldNotDetermineCoachPossessionException
import com.fcfb.discord.refbot.exception.CouldNotDetermineTeamPossessionException
import com.fcfb.discord.refbot.exception.NoMessageContentFoundException
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameMode
import com.fcfb.discord.refbot.model.enums.play.PlayCall
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.model.enums.play.Scenario.PLAY_RESULT
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.optional.Optional
import dev.kord.core.Kord
import dev.kord.core.cache.data.EmbedData
import dev.kord.core.cache.data.EmbedFooterData
import dev.kord.core.entity.User

class GameMessageContentBuilder(
    private val gameDescriptionUtils: GameDescriptionUtils,
    private val gameWriteupClient: GameWriteupClient,
    private val scorebugClient: ScorebugClient,
    private val fcfbUserClient: FCFBUserClient,
) {
    suspend fun createGameMessage(
        client: Kord,
        game: Game,
        scenario: Scenario,
        play: Play?,
        timeoutCalled: Boolean = false,
        includePings: Boolean = true,
    ): Pair<Pair<String, EmbedData?>, List<User?>> {
        val (messageContent, playWriteup) = fetchWriteupContent(scenario, play)

        if (messageContent == "") {
            throw NoMessageContentFoundException(scenario.description)
        }

        val homeCoaches = game.homeCoachDiscordIds.map { client.getUser(Snowflake(it)) }
        val awayCoaches = game.awayCoachDiscordIds.map { client.getUser(Snowflake(it)) }

        val (writeupOffensiveCoaches, writeupDefensiveCoaches) =
            resolveOffensiveAndDefensive(game, play, homeCoaches, awayCoaches)
                ?: throw CouldNotDetermineCoachPossessionException(game.gameId)

        val (offensiveTeam, defensiveTeam) =
            resolveOffensiveAndDefensive(game, play, game.homeTeam, game.awayTeam)
                ?: throw CouldNotDetermineTeamPossessionException(game.gameId)

        val (offensiveCoaches, defensiveCoaches) =
            resolveOffensiveAndDefensive(game, null, homeCoaches, awayCoaches)
                ?: throw CouldNotDetermineCoachPossessionException(game.gameId)

        val replacements =
            buildReplacements(
                game,
                play,
                scenario,
                playWriteup,
                timeoutCalled,
                offensiveTeam,
                defensiveTeam,
                homeCoaches,
                awayCoaches,
                writeupOffensiveCoaches,
                writeupDefensiveCoaches,
            )

        val processedPlayWriteup = applyPlaceholderReplacements(playWriteup, replacements)
        val finalReplacements = replacements + mapOf("{play_writeup}" to processedPlayWriteup)

        var messageText = messageContent
        finalReplacements.forEach { (placeholder, replacement) ->
            if (placeholder in messageText) {
                messageText = messageText.replace(placeholder, replacement ?: "")
            }
        }

        messageText = applyChewModeNotice(messageText, game, scenario, playWriteup)
        messageText += "\n\n" + gameLinks(game, play)

        if (scenario == Scenario.GAME_START) {
            val scheduleLines =
                buildList {
                    gameDescriptionUtils.formatKickoff(game)?.let { add(it) }
                    gameDescriptionUtils.formatWeather(game)?.let { add(it) }
                }
            if (scheduleLines.isNotEmpty()) {
                messageText = "${scheduleLines.joinToString("\n")}\n\n$messageText"
            }
        }

        val scorebug = scorebugClient.getScorebugByGameId(game.gameId)

        if (scenario in SCOREBUG_EXCLUDED_SCENARIOS) {
            return createGameMessageWithoutScorebug(
                game,
                scenario,
                messageText,
                homeCoaches,
                awayCoaches,
                offensiveCoaches,
                defensiveCoaches,
                includePings,
            )
        }

        return if (scorebug != null) {
            createGameMessageWithScorebug(
                game,
                scenario,
                messageText,
                homeCoaches,
                awayCoaches,
                offensiveCoaches,
                defensiveCoaches,
                scorebug,
                includePings,
            )
        } else {
            createGameMessageWithFallbackScorebug(
                game,
                scenario,
                messageText,
                homeCoaches,
                awayCoaches,
                offensiveCoaches,
                defensiveCoaches,
                includePings,
            )
        }
    }

    private suspend fun fetchWriteupContent(
        scenario: Scenario,
        play: Play?,
    ): Pair<String, String?> =
        when {
            scenario in MESSAGE_ONLY_SCENARIOS -> {
                val messageContent =
                    fetchWriteup(scenario, null)
                        ?: throw NoMessageContentFoundException(PLAY_RESULT.description)
                messageContent to null
            }
            play?.playCall in PLAY_CALL_SCENARIOS -> {
                val writeup =
                    fetchWriteup(scenario, play?.playCall)
                        ?: throw NoMessageContentFoundException(scenario.description)
                val messageContent =
                    fetchWriteup(PLAY_RESULT, null)
                        ?: throw NoMessageContentFoundException(PLAY_RESULT.description)
                messageContent to writeup
            }
            else -> {
                val writeup =
                    fetchWriteup(scenario, null)
                        ?: throw NoMessageContentFoundException(scenario.description)
                val messageContent =
                    fetchWriteup(PLAY_RESULT, null)
                        ?: throw NoMessageContentFoundException(PLAY_RESULT.description)
                messageContent to writeup
            }
        }

    private suspend fun fetchWriteup(
        scenario: Scenario,
        playCall: PlayCall?,
    ): String? = gameWriteupClient.getGameMessageByScenario(scenario, playCall).keys.firstOrNull()

    /**
     * Resolves the (offensive, defensive) pair from play-level possession when [play] is present,
     * otherwise from game-level possession. Returns null when possession cannot be determined.
     */
    private fun <T> resolveOffensiveAndDefensive(
        game: Game,
        play: Play?,
        home: T,
        away: T,
    ): Pair<T, T>? {
        val possession = play?.possession ?: game.possession
        return when (possession) {
            TeamSide.HOME -> home to away
            TeamSide.AWAY -> away to home
            else -> null
        }
    }

    private fun buildReplacements(
        game: Game,
        play: Play?,
        scenario: Scenario,
        playWriteup: String?,
        timeoutCalled: Boolean,
        offensiveTeam: String,
        defensiveTeam: String,
        homeCoaches: List<User?>,
        awayCoaches: List<User?>,
        writeupOffensiveCoaches: List<User?>,
        writeupDefensiveCoaches: List<User?>,
    ): Map<String, String?> =
        mapOf(
            "{kicking_team}" to offensiveTeam,
            "{receiving_team}" to defensiveTeam,
            "{home_coach}" to gameDescriptionUtils.joinMentions(homeCoaches),
            "{away_coach}" to gameDescriptionUtils.joinMentions(awayCoaches),
            "{offensive_coach}" to gameDescriptionUtils.joinMentions(writeupOffensiveCoaches),
            "{defensive_coach}" to gameDescriptionUtils.joinMentions(writeupDefensiveCoaches),
            "{offensive_team}" to offensiveTeam,
            "{defensive_team}" to defensiveTeam,
            "{clock_info}" to gameDescriptionUtils.getClockInfo(game),
            "{play_time}" to gameDescriptionUtils.getPlayTimeInfo(game, play),
            "{clock}" to game.clock,
            "{quarter}" to gameDescriptionUtils.toOrdinal(game.quarter),
            "{offensive_number}" to (play?.offensiveNumber ?: "None"),
            "{defensive_number}" to (play?.defensiveNumber ?: "None"),
            "{difference}" to (play?.difference?.toString() ?: "None"),
            "{actual_result}" to (play?.actualResult?.description ?: "None"),
            "{result}" to (play?.result?.name ?: "None"),
            "{timeout_called}" to gameDescriptionUtils.getTimeoutMessage(game, play, timeoutCalled),
            "{clock_status}" to if (game.clockStopped) "The clock is stopped." else "The clock is running.",
            "{game_mode_changed_by}" to (game.gameModeSetBy ?: "an admin"),
            "{game_status}" to
                if (game.gameMode == GameMode.CHEW && playWriteup == null && scenario !in NUMBER_REQUEST_SCENARIOS) {
                    " The game is in chew mode."
                } else {
                    ""
                },
            "{ball_location}" to gameDescriptionUtils.getLocationDescription(game),
            "{ball_location_scenario}" to gameDescriptionUtils.getBallLocationScenarioMessage(game, play),
            "{dog_deadline}" to game.gameTimer.toString(),
            "{play_options}" to gameDescriptionUtils.getPlayOptions(game),
            "{outcome}" to gameDescriptionUtils.getOutcomeMessage(game),
            "{offending_team}" to gameDescriptionUtils.getOffendingTeam(game),
            "{previous_play}" to gameDescriptionUtils.getPreviousPlayInfo(play),
            "<br>" to "\n",
        )

    private fun applyChewModeNotice(
        content: String,
        game: Game,
        scenario: Scenario,
        playWriteup: String?,
    ): String {
        if (game.gameMode != GameMode.CHEW) return content
        return when {
            playWriteup != null -> "$CHEW_MODE_PLAY_RESULT_HEADER\n\n$content"
            scenario in NUMBER_REQUEST_SCENARIOS ->
                content.replaceFirst(NUMBER_PROMPT_ANCHOR, "$NUMBER_PROMPT_ANCHOR\n\n$CHEW_MODE_NUMBER_REQUEST_NOTICE")
            else -> content
        }
    }

    private suspend fun createGameMessageWithoutScorebug(
        game: Game,
        scenario: Scenario,
        messageContent: String?,
        homeCoaches: List<User?>,
        awayCoaches: List<User?>,
        offensiveCoaches: List<User?>,
        defensiveCoaches: List<User?>,
        includePings: Boolean,
    ): Pair<Pair<String, EmbedData?>, List<User?>> {
        val title = gameDescriptionUtils.getGameEmbedTitle(game)
        val embedData =
            EmbedData(
                title = Optional.Value(title),
                description = Optional.Value(messageContent ?: ""),
                footer = Optional.Value(EmbedFooterData(text = gameDescriptionUtils.getFormattedFooterText(game))),
            )

        val messageToSend = if (includePings) appendUserPings(game, scenario, homeCoaches, awayCoaches, offensiveCoaches) else ""

        return (messageToSend to embedData) to defensiveCoaches
    }

    private suspend fun createGameMessageWithFallbackScorebug(
        game: Game,
        scenario: Scenario,
        messageContent: String?,
        homeCoaches: List<User?>,
        awayCoaches: List<User?>,
        offensiveCoaches: List<User?>,
        defensiveCoaches: List<User?>,
        includePings: Boolean,
    ): Pair<Pair<String, EmbedData?>, List<User?>> {
        val textScorebug =
            buildString {
                append("\n\n----------------\n")
                append("**" + game.homeTeam).append(":** ").append(game.homeScore).append("\n")
                append("**" + game.awayTeam).append(":** ").append(game.awayScore).append("\n")
                append("----------------\n")
            }
        val title = gameDescriptionUtils.getGameEmbedTitle(game)
        val embedData =
            EmbedData(
                title = Optional.Value(title),
                description = Optional.Value(messageContent + textScorebug),
                footer = Optional.Value(EmbedFooterData(text = gameDescriptionUtils.getFormattedFooterText(game))),
            )

        val messageToSend = if (includePings) appendUserPings(game, scenario, homeCoaches, awayCoaches, offensiveCoaches) else ""

        return (messageToSend to embedData) to defensiveCoaches
    }

    private suspend fun createGameMessageWithScorebug(
        game: Game,
        scenario: Scenario,
        messageContent: String?,
        homeCoaches: List<User?>,
        awayCoaches: List<User?>,
        offensiveCoaches: List<User?>,
        defensiveCoaches: List<User?>,
        scorebug: ByteArray,
        includePings: Boolean,
    ): Pair<Pair<String, EmbedData?>, List<User?>> {
        val embedData =
            gameDescriptionUtils.getScorebugEmbed(scorebug, game, messageContent)
                ?: return createGameMessageWithoutScorebug(
                    game,
                    scenario,
                    messageContent,
                    homeCoaches,
                    awayCoaches,
                    offensiveCoaches,
                    defensiveCoaches,
                    includePings,
                )

        val messageToSend = if (includePings) appendUserPings(game, scenario, homeCoaches, awayCoaches, offensiveCoaches) else ""

        return (messageToSend to embedData) to defensiveCoaches
    }

    private fun applyPlaceholderReplacements(
        text: String?,
        replacements: Map<String, String?>,
    ): String {
        if (text == null) return ""

        var processedText: String = text
        replacements.forEach { (placeholder, replacement) ->
            if (placeholder in processedText) {
                processedText = processedText.replace(placeholder, replacement ?: "")
            }
        }
        return processedText
    }

    private suspend fun appendUserPings(
        game: Game,
        scenario: Scenario,
        homeCoaches: List<User?>,
        awayCoaches: List<User?>,
        offensiveCoaches: List<User?>,
    ): String {
        return buildString {
            when (scenario) {
                Scenario.GAME_START, Scenario.COIN_TOSS_CHOICE, Scenario.GAME_OVER,
                !in listOf(Scenario.DM_NUMBER_REQUEST, Scenario.NORMAL_NUMBER_REQUEST),
                -> {
                    if (scenario == Scenario.FIRST_DELAY_OF_GAME_WARNING) {
                        val homeCoachesFCFB =
                            game.homeCoachDiscordIds.map {
                                fcfbUserClient.getUserByDiscordId(it).keys.firstOrNull()
                            }
                        val awayCoachesFCFB =
                            game.awayCoachDiscordIds.map {
                                fcfbUserClient.getUserByDiscordId(it).keys.firstOrNull()
                            }

                        val pingableHomeCoaches =
                            homeCoaches.filterIndexed { index, _ ->
                                homeCoachesFCFB.getOrNull(index)?.delayOfGameWarningOptOut != true
                            }
                        val pingableAwayCoaches =
                            awayCoaches.filterIndexed { index, _ ->
                                awayCoachesFCFB.getOrNull(index)?.delayOfGameWarningOptOut != true
                            }

                        val mentions = gameDescriptionUtils.joinMentions(pingableHomeCoaches + pingableAwayCoaches)
                        if (mentions.isNotEmpty()) {
                            append("\n\n").append(mentions)
                        }
                    } else {
                        append("\n\n").append(gameDescriptionUtils.joinMentions(homeCoaches))
                        append(" ").append(gameDescriptionUtils.joinMentions(awayCoaches))
                    }
                }
                Scenario.NORMAL_NUMBER_REQUEST -> {
                    append("\n\n").append(gameDescriptionUtils.joinMentions(offensiveCoaches))
                }
                else -> {}
            }
        }
    }

    companion object {
        private const val CHEW_MODE_PLAY_RESULT_HEADER = "The game is currently in chew mode"
        private const val CHEW_MODE_NUMBER_REQUEST_NOTICE = "**The game is in chew mode**"
        private const val NUMBER_PROMPT_ANCHOR = "1 and 1500 (inclusive)"
        private val NUMBER_REQUEST_SCENARIOS =
            setOf(
                Scenario.DM_NUMBER_REQUEST,
                Scenario.KICKOFF_NUMBER_REQUEST,
                Scenario.NORMAL_NUMBER_REQUEST,
            )
        private val MESSAGE_ONLY_SCENARIOS =
            setOf(
                Scenario.DM_NUMBER_REQUEST,
                Scenario.KICKOFF_NUMBER_REQUEST,
                Scenario.NORMAL_NUMBER_REQUEST,
                Scenario.GAME_START,
                Scenario.COIN_TOSS_CHOICE,
                Scenario.OVERTIME_COIN_TOSS_CHOICE,
                Scenario.OVERTIME_START,
                Scenario.GAME_OVER,
                Scenario.END_OF_HALF,
                Scenario.DELAY_OF_GAME,
                Scenario.FIRST_DELAY_OF_GAME_WARNING,
                Scenario.SECOND_DELAY_OF_GAME_WARNING,
                Scenario.DELAY_OF_GAME_NOTIFICATION,
                Scenario.CHEW_MODE_ENABLED,
                Scenario.CHEW_MODE_DISABLED,
                Scenario.PREGAME_DELAY_OF_GAME_NOTIFICATION,
            )
        private val PLAY_CALL_SCENARIOS =
            setOf(
                PlayCall.PASS,
                PlayCall.RUN,
                PlayCall.PUNT,
                PlayCall.FIELD_GOAL,
                PlayCall.KICKOFF_NORMAL,
                PlayCall.KICKOFF_SQUIB,
                PlayCall.KICKOFF_ONSIDE,
            )
        private val SCOREBUG_EXCLUDED_SCENARIOS =
            setOf(
                Scenario.NORMAL_NUMBER_REQUEST,
                Scenario.CHEW_MODE_ENABLED,
                Scenario.CHEW_MODE_DISABLED,
                Scenario.FIRST_DELAY_OF_GAME_WARNING,
                Scenario.SECOND_DELAY_OF_GAME_WARNING,
            )
    }

    private fun gameLinks(
        game: Game,
        play: Play?,
    ): String =
        listOfNotNull(
            play?.let { "[Play Details](https://fakecollegefootball.com/play-details/${it.playId})" },
            "[Game Details](https://fakecollegefootball.com/game-details/${game.gameId})",
            "[Ranges](https://docs.google.com/spreadsheets/d/1yXG2Xe1W_G5uq_1Tus3AbP4u8HOwjgmJ1LOQDV-dhvc/edit#gid=1822037032)",
        ).joinToString("\n")
}
