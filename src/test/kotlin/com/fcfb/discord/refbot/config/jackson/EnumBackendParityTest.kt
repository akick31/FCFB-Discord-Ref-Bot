package com.fcfb.discord.refbot.config.jackson

import com.fasterxml.jackson.databind.ObjectMapper
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.GameMode
import com.fcfb.discord.refbot.model.enums.game.GameStatus
import com.fcfb.discord.refbot.model.enums.game.GameType
import com.fcfb.discord.refbot.model.enums.game.GameWarning
import com.fcfb.discord.refbot.model.enums.game.TVChannel
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.gameflow.CoinTossChoice
import com.fcfb.discord.refbot.model.enums.gameflow.OvertimeCoinTossChoice
import com.fcfb.discord.refbot.model.enums.message.Error
import com.fcfb.discord.refbot.model.enums.message.Info
import com.fcfb.discord.refbot.model.enums.message.MessageType
import com.fcfb.discord.refbot.model.enums.play.ActualResult
import com.fcfb.discord.refbot.model.enums.play.PlayCall
import com.fcfb.discord.refbot.model.enums.play.PlayType
import com.fcfb.discord.refbot.model.enums.play.RunoffType
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.DefensivePlaybook
import com.fcfb.discord.refbot.model.enums.team.OffensivePlaybook
import com.fcfb.discord.refbot.model.enums.team.Subdivision
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.model.enums.user.CoachPosition
import com.fcfb.discord.refbot.model.enums.user.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * backendValues are frozen copies of the FCFB-Backend enum constants, so update them whenever the backend adds a value.
 * Bot-only extras (the DELAY_OF_GAME variants) are never sent by the backend.
 */
class EnumBackendParityTest {
    private val gameMapper = JacksonConfig().configureGameMapping()
    private val plainMapper = ObjectMapper()

    @Test
    fun gameDayMatchesBackend() {
        val backendValues = listOf("TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")
        assertValuesMatch(GameDay::class.java, backendValues)
        assertRoundTrip(gameMapper, GameDay::class.java)
    }

    @Test
    fun gameModeMatchesBackend() {
        val backendValues = listOf("NORMAL", "CHEW")
        assertValuesMatch(GameMode::class.java, backendValues)
        assertRoundTrip(gameMapper, GameMode::class.java)
    }

    @Test
    fun gameStatusMatchesBackend() {
        val backendValues =
            listOf(
                "PREGAME",
                "OPENING_KICKOFF",
                "IN_PROGRESS",
                "HALFTIME",
                "FINAL",
                "END_OF_REGULATION",
                "OVERTIME",
            )
        assertValuesMatch(GameStatus::class.java, backendValues)
        assertRoundTrip(gameMapper, GameStatus::class.java)
    }

    @Test
    fun gameTypeMatchesBackend() {
        val backendValues =
            listOf(
                "OUT_OF_CONFERENCE",
                "CONFERENCE_GAME",
                "CONFERENCE_CHAMPIONSHIP",
                "PLAYOFFS",
                "NATIONAL_CHAMPIONSHIP",
                "BOWL",
                "SCRIMMAGE",
            )
        assertValuesMatch(GameType::class.java, backendValues)
        assertRoundTrip(gameMapper, GameType::class.java)
    }

    @Test
    fun gameWarningMatchesBackend() {
        val backendValues = listOf("NONE", "FIRST_WARNING", "SECOND_WARNING")
        assertValuesMatch(GameWarning::class.java, backendValues)
        assertRoundTrip(plainMapper, GameWarning::class.java)
    }

    @Test
    fun tvChannelMatchesBackend() {
        val backendValues =
            listOf(
                "ABC",
                "CBS",
                "ESPN",
                "ESPN2",
                "FOX",
                "FS1",
                "FS2",
                "NBC",
                "ACC_NETWORK",
                "BIG_TEN_NETWORK",
                "CBS_SPORTS_NETWORK",
                "THE_CW",
                "ESPNU",
                "ESPN_PLUS",
                "SEC_NETWORK",
                "TNT",
                "PAC_12_NETWORK",
                "PEACOCK",
                "ESPNEWS",
            )
        assertValuesMatch(TVChannel::class.java, backendValues)
        assertRoundTrip(gameMapper, TVChannel::class.java)
    }

    @Test
    fun timeSlotMatchesBackend() {
        val backendValues = listOf("NOON", "AFTERNOON", "PRIMETIME", "LATE_NIGHT")
        assertValuesMatch(TimeSlot::class.java, backendValues)
        assertRoundTrip(gameMapper, TimeSlot::class.java)
    }

    @Test
    fun weatherConditionMatchesBackend() {
        val backendValues =
            listOf(
                "CLEAR",
                "PARTLY_CLOUDY",
                "OVERCAST",
                "RAIN",
                "HEAVY_RAIN",
                "SNOW",
                "HEAVY_SNOW",
                "FOG",
                "INDOOR",
            )
        assertValuesMatch(WeatherCondition::class.java, backendValues)
        assertRoundTrip(gameMapper, WeatherCondition::class.java)
    }

    @Test
    fun coinTossChoiceMatchesBackend() {
        val backendValues = listOf("RECEIVE", "DEFER")
        assertValuesMatch(CoinTossChoice::class.java, backendValues)
        assertRoundTrip(plainMapper, CoinTossChoice::class.java)
    }

    @Test
    fun overtimeCoinTossChoiceMatchesBackend() {
        val backendValues = listOf("OFFENSE", "DEFENSE")
        assertValuesMatch(OvertimeCoinTossChoice::class.java, backendValues)
        assertRoundTrip(plainMapper, OvertimeCoinTossChoice::class.java)
    }

    @Test
    fun actualResultMatchesBackend() {
        val backendValues =
            listOf(
                "FIRST_DOWN",
                "GAIN",
                "NO_GAIN",
                "LOSS",
                "TURNOVER_ON_DOWNS",
                "TOUCHDOWN",
                "SAFETY",
                "TURNOVER",
                "TURNOVER_TOUCHDOWN",
                "KICKING_TEAM_TOUCHDOWN",
                "RETURN_TOUCHDOWN",
                "MUFFED_KICK",
                "KICKOFF",
                "SUCCESSFUL_ONSIDE",
                "FAILED_ONSIDE",
                "GOOD",
                "NO_GOOD",
                "BLOCKED",
                "KICK_SIX",
                "DEFENSE_TWO_POINT",
                "SUCCESS",
                "FAILED",
                "SPIKE",
                "KNEEL",
                "PUNT",
                "PUNT_RETURN_TOUCHDOWN",
                "PUNT_TEAM_TOUCHDOWN",
                "MUFFED_PUNT",
                "DELAY_OF_GAME",
                "END_OF_HALF",
                "END_OF_GAME",
            )
        assertValuesMatch(
            ActualResult::class.java,
            backendValues,
            extras = listOf("DELAY_OF_GAME_HOME", "DELAY_OF_GAME_AWAY"),
        )
        assertRoundTrip(gameMapper, ActualResult::class.java)
    }

    @Test
    fun playCallMatchesBackend() {
        val backendValues =
            listOf(
                "RUN",
                "PASS",
                "SPIKE",
                "KNEEL",
                "FIELD_GOAL",
                "PAT",
                "TWO_POINT",
                "KICKOFF_NORMAL",
                "KICKOFF_ONSIDE",
                "KICKOFF_SQUIB",
                "PUNT",
            )
        assertValuesMatch(PlayCall::class.java, backendValues)
        assertRoundTrip(gameMapper, PlayCall::class.java)
    }

    @Test
    fun playTypeMatchesBackend() {
        val backendValues = listOf("NORMAL", "KICKOFF", "PAT")
        assertValuesMatch(PlayType::class.java, backendValues)
        assertRoundTrip(gameMapper, PlayType::class.java)
    }

    @Test
    fun runoffTypeMatchesBackend() {
        val backendValues = listOf("FINAL", "CHEW", "HURRY", "NORMAL", "NONE")
        assertValuesMatch(RunoffType::class.java, backendValues)
        assertRoundTrip(gameMapper, RunoffType::class.java)
    }

    @Test
    fun scenarioMatchesBackend() {
        val backendValues =
            listOf(
                "GAME_START",
                "PLAY_RESULT",
                "COIN_TOSS",
                "COIN_TOSS_CHOICE",
                "OVERTIME_START",
                "OVERTIME_COIN_TOSS",
                "OVERTIME_COIN_TOSS_CHOICE",
                "KICKOFF_NUMBER_REQUEST",
                "NORMAL_NUMBER_REQUEST",
                "DM_NUMBER_REQUEST",
                "GOOD",
                "NO_GOOD",
                "SUCCESS",
                "FAILED",
                "NO_GAIN",
                "INCOMPLETE",
                "LOSS_OF_10_YARDS",
                "LOSS_OF_7_YARDS",
                "LOSS_OF_5_YARDS",
                "LOSS_OF_3_YARDS",
                "LOSS_OF_2_YARDS",
                "LOSS_OF_1_YARD",
                "GAIN_OF_1_YARD",
                "GAIN_OF_2_YARDS",
                "GAIN_OF_3_YARDS",
                "GAIN_OF_4_YARDS",
                "GAIN_OF_5_YARDS",
                "GAIN_OF_6_YARDS",
                "GAIN_OF_7_YARDS",
                "GAIN_OF_8_YARDS",
                "GAIN_OF_9_YARDS",
                "GAIN_OF_10_YARDS",
                "GAIN_OF_11_YARDS",
                "GAIN_OF_12_YARDS",
                "GAIN_OF_13_YARDS",
                "GAIN_OF_14_YARDS",
                "GAIN_OF_15_YARDS",
                "GAIN_OF_16_YARDS",
                "GAIN_OF_17_YARDS",
                "GAIN_OF_18_YARDS",
                "GAIN_OF_19_YARDS",
                "GAIN_OF_20_YARDS",
                "GAIN_OF_25_YARDS",
                "GAIN_OF_30_YARDS",
                "GAIN_OF_35_YARDS",
                "GAIN_OF_40_YARDS",
                "GAIN_OF_45_YARDS",
                "GAIN_OF_50_YARDS",
                "GAIN_OF_55_YARDS",
                "GAIN_OF_60_YARDS",
                "GAIN_OF_65_YARDS",
                "GAIN_OF_70_YARDS",
                "GAIN_OF_75_YARDS",
                "GAIN_OF_80_YARDS",
                "TURNOVER_PLUS_20_YARDS",
                "TURNOVER_PLUS_15_YARDS",
                "TURNOVER_PLUS_10_YARDS",
                "TURNOVER_PLUS_5_YARDS",
                "TURNOVER",
                "TURNOVER_MINUS_5_YARDS",
                "TURNOVER_MINUS_10_YARDS",
                "TURNOVER_MINUS_15_YARDS",
                "TURNOVER_MINUS_20_YARDS",
                "TURNOVER_ON_DOWNS",
                "TURNOVER_TOUCHDOWN",
                "TOUCHDOWN",
                "SAFETY",
                "FUMBLE",
                "FIVE_YARD_RETURN",
                "TEN_YARD_RETURN",
                "TWENTY_YARD_RETURN",
                "THIRTY_YARD_RETURN",
                "THIRTY_FIVE_YARD_RETURN",
                "FORTY_YARD_RETURN",
                "FORTY_FIVE_YARD_RETURN",
                "FIFTY_YARD_RETURN",
                "SIXTY_FIVE_YARD_RETURN",
                "TOUCHBACK",
                "RETURN_TOUCHDOWN",
                "RECOVERED",
                "FAILED_ONSIDE",
                "DEFENSE_TWO_POINT",
                "SPIKE",
                "KNEEL",
                "BLOCKED_PUNT",
                "PUNT_RETURN_TOUCHDOWN",
                "BLOCKED_FIELD_GOAL",
                "KICK_SIX",
                "FIVE_YARD_PUNT",
                "TEN_YARD_PUNT",
                "FIFTEEN_YARD_PUNT",
                "TWENTY_YARD_PUNT",
                "TWENTY_FIVE_YARD_PUNT",
                "THIRTY_YARD_PUNT",
                "THIRTY_FIVE_YARD_PUNT",
                "FORTY_YARD_PUNT",
                "FORTY_FIVE_YARD_PUNT",
                "FIFTY_YARD_PUNT",
                "FIFTY_FIVE_YARD_PUNT",
                "SIXTY_YARD_PUNT",
                "SIXTY_FIVE_YARD_PUNT",
                "SEVENTY_YARD_PUNT",
                "FIRST_DELAY_OF_GAME_WARNING",
                "SECOND_DELAY_OF_GAME_WARNING",
                "DELAY_OF_GAME_NOTIFICATION",
                "PREGAME_DELAY_OF_GAME_NOTIFICATION",
                "DELAY_OF_GAME_HOME",
                "DELAY_OF_GAME_AWAY",
                "CHEW_MODE_ENABLED",
                "CHEW_MODE_DISABLED",
                "GAME_OVER",
                "END_OF_HALF",
                "END_OF_GAME",
            )
        assertValuesMatch(Scenario::class.java, backendValues, extras = listOf("DELAY_OF_GAME"))
        assertRoundTrip(gameMapper, Scenario::class.java)
    }

    @Test
    fun platformMatchesBackend() {
        val backendValues = listOf("DISCORD")
        assertValuesMatch(Platform::class.java, backendValues)
        assertRoundTrip(gameMapper, Platform::class.java)
    }

    @Test
    fun defensivePlaybookMatchesBackend() {
        val backendValues = listOf("FOUR_THREE", "THREE_FOUR", "FIVE_TWO", "FOUR_FOUR", "THREE_THREE_FIVE")
        assertValuesMatch(DefensivePlaybook::class.java, backendValues)
        assertRoundTrip(gameMapper, DefensivePlaybook::class.java)
    }

    @Test
    fun offensivePlaybookMatchesBackend() {
        val backendValues = listOf("FLEXBONE", "AIR_RAID", "PRO", "SPREAD", "WEST_COAST")
        assertValuesMatch(OffensivePlaybook::class.java, backendValues)
        assertRoundTrip(gameMapper, OffensivePlaybook::class.java)
    }

    @Test
    fun subdivisionMatchesBackend() {
        val backendValues = listOf("FCFB", "FBS", "FCS", "FAKE")
        assertValuesMatch(Subdivision::class.java, backendValues)
        assertRoundTrip(gameMapper, Subdivision::class.java)
    }

    @Test
    fun teamSideMatchesBackend() {
        val backendValues = listOf("HOME", "AWAY")
        assertValuesMatch(TeamSide::class.java, backendValues)
        assertRoundTrip(gameMapper, TeamSide::class.java)
    }

    @Test
    fun coachPositionMatchesBackend() {
        val backendValues = listOf("HEAD_COACH", "OFFENSIVE_COORDINATOR", "DEFENSIVE_COORDINATOR", "RETIRED")
        assertValuesMatch(CoachPosition::class.java, backendValues)
        assertRoundTrip(gameMapper, CoachPosition::class.java)
    }

    @Test
    fun userRoleMatchesBackend() {
        val backendValues = listOf("USER", "CONFERENCE_COMMISSIONER", "ADMIN")
        assertValuesMatch(UserRole::class.java, backendValues)
        assertRoundTrip(gameMapper, UserRole::class.java)
    }

    @Test
    fun errorRoundTrips() {
        assertRoundTrip(plainMapper, Error::class.java)
    }

    @Test
    fun infoRoundTrips() {
        assertRoundTrip(plainMapper, Info::class.java)
    }

    @Test
    fun messageTypeRoundTrips() {
        assertRoundTrip(plainMapper, MessageType::class.java)
    }

    private fun <T : Enum<T>> assertValuesMatch(
        clazz: Class<T>,
        backendValues: List<String>,
        extras: List<String> = emptyList(),
    ) {
        assertEquals((backendValues + extras).toSet(), clazz.enumConstants.map { it.name }.toSet())
    }

    private fun <T : Enum<T>> assertRoundTrip(
        mapper: ObjectMapper,
        clazz: Class<T>,
    ) {
        for (value in clazz.enumConstants) {
            val json = mapper.writeValueAsString(value)
            assertEquals("\"${value.name}\"", json)
            assertEquals(value, mapper.readValue(json, clazz))
        }
    }
}
