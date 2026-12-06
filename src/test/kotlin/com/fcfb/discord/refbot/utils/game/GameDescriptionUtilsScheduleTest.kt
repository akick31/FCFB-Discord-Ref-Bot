package com.fcfb.discord.refbot.utils.game

import com.fcfb.discord.refbot.api.team.ConferenceClient
import com.fcfb.discord.refbot.api.team.TeamClient
import com.fcfb.discord.refbot.model.domain.testGame
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameDescriptionUtilsScheduleTest {
    private val utils = GameDescriptionUtils(mockk<TeamClient>(), mockk<ConferenceClient>())

    @Test
    fun kickoffWithDayAndSlot() {
        val line =
            utils.formatKickoff(
                testGame(
                    gameDay = GameDay.SATURDAY,
                    timeSlot = TimeSlot.PRIMETIME,
                    weatherCondition = WeatherCondition.HEAVY_SNOW,
                    temperatureF = 24,
                    windMph = 12,
                ),
            )

        assertEquals("**Kickoff**: Saturday, 7:30 PM ET", line)
    }

    @Test
    fun kickoffWithoutDayShowsTimeOnly() {
        val line = utils.formatKickoff(testGame(timeSlot = TimeSlot.LATE_NIGHT))

        assertEquals("**Kickoff**: 10:30 PM ET", line)
    }

    @Test
    fun dayOnly() {
        assertEquals("**Kickoff**: Friday", utils.formatKickoff(testGame(gameDay = GameDay.FRIDAY)))
    }

    @Test
    fun nullWhenNoDayOrSlot() {
        assertNull(utils.formatKickoff(testGame()))
    }

    @Test
    fun weatherWithConditionTemperatureAndWind() {
        val line =
            utils.formatWeather(
                testGame(
                    gameDay = GameDay.SATURDAY,
                    timeSlot = TimeSlot.PRIMETIME,
                    weatherCondition = WeatherCondition.HEAVY_SNOW,
                    temperatureF = 24,
                    windMph = 12,
                ),
            )

        assertEquals("**Weather**: Heavy Snow, 24°F, wind 12 mph", line)
    }

    @Test
    fun indoorShowsNoTemperatureOrWind() {
        val line =
            utils.formatWeather(
                testGame(
                    gameDay = GameDay.WEDNESDAY,
                    timeSlot = TimeSlot.NOON,
                    weatherCondition = WeatherCondition.INDOOR,
                    temperatureF = 70,
                    windMph = 5,
                ),
            )

        assertEquals("**Weather**: Indoor", line)
    }

    @Test
    fun windWithoutTemperature() {
        val line =
            utils.formatWeather(
                testGame(
                    timeSlot = TimeSlot.LATE_NIGHT,
                    weatherCondition = WeatherCondition.RAIN,
                    windMph = 15,
                ),
            )

        assertEquals("**Weather**: Rain, wind 15 mph", line)
    }

    @Test
    fun weatherOnlyWhenNoDayOrSlot() {
        val line = utils.formatWeather(testGame(weatherCondition = WeatherCondition.SNOW, temperatureF = -2))

        assertEquals("**Weather**: Snow, -2°F", line)
    }

    @Test
    fun nullWhenNoWeatherCondition() {
        assertNull(utils.formatWeather(testGame()))
    }
}
