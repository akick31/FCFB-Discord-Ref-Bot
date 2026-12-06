package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.GameWriteupClient
import com.fcfb.discord.refbot.api.game.ScorebugClient
import com.fcfb.discord.refbot.api.team.ConferenceClient
import com.fcfb.discord.refbot.api.team.TeamClient
import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.testGame
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.play.Scenario
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import dev.kord.core.Kord
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GameMessageContentBuilderGameStartTest {
    private val gameDescriptionUtils = GameDescriptionUtils(mockk<TeamClient>(), mockk<ConferenceClient>())
    private val gameWriteupClient = mockk<GameWriteupClient>()
    private val scorebugClient = mockk<ScorebugClient>()
    private val fcfbUserClient = mockk<FCFBUserClient>()
    private val kord = mockk<Kord>()

    private val builder =
        GameMessageContentBuilder(
            gameDescriptionUtils,
            gameWriteupClient,
            scorebugClient,
            fcfbUserClient,
        )

    @Test
    fun openingMessageStartsWithScheduleLineWhenFieldsAreSet() =
        runTest {
            stubWriteup()

            val (content, _) = builder.createGameMessage(kord, game(withSchedule = true), Scenario.GAME_START, null)

            val description = content.second?.description?.value
            assertEquals(GAME_START_SCHEDULE_LINES + "\n\n" + GAME_START_TEMPLATE + "\n\n" + GAME_LINKS + SCOREBUG, description)
        }

    @Test
    fun openingMessageIsUnchangedWhenScheduleFieldsAreNull() =
        runTest {
            stubWriteup()

            val (content, _) = builder.createGameMessage(kord, game(withSchedule = false), Scenario.GAME_START, null)

            val description = content.second?.description?.value
            assertEquals(GAME_START_TEMPLATE + "\n\n" + GAME_LINKS + SCOREBUG, description)
        }

    private fun stubWriteup() {
        coEvery { gameWriteupClient.getGameMessageByScenario(Scenario.GAME_START, null) } returns
            mapOf(GAME_START_TEMPLATE to null)
        coEvery { scorebugClient.getScorebugByGameId(7) } returns null
    }

    private fun game(withSchedule: Boolean): Game =
        testGame(
            gameDay = if (withSchedule) GameDay.SATURDAY else null,
            timeSlot = if (withSchedule) TimeSlot.PRIMETIME else null,
            weatherCondition = if (withSchedule) WeatherCondition.HEAVY_SNOW else null,
            temperatureF = if (withSchedule) 24 else null,
            windMph = if (withSchedule) 12 else null,
        )

    companion object {
        const val GAME_START_TEMPLATE = "The season opener is about to begin."
        const val GAME_START_SCHEDULE_LINES = "**Kickoff**: Saturday, 7:30 PM ET\n**Weather**: Heavy Snow, 24°F, wind 12 mph"
        const val GAME_LINKS =
            "[Game Details](https://fakecollegefootball.com/game-details/7)\n" +
                "[Ranges](https://docs.google.com/spreadsheets/d/1yXG2Xe1W_G5uq_1Tus3AbP4u8HOwjgmJ1LOQDV-dhvc/edit#gid=1822037032)"
        const val SCOREBUG =
            "\n\n----------------\n**Texas:** 10\n**Oklahoma:** 7\n----------------\n"
    }
}
