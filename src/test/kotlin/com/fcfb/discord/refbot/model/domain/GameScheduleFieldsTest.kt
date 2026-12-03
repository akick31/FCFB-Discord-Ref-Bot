package com.fcfb.discord.refbot.model.domain

import com.fcfb.discord.refbot.config.jackson.JacksonConfig
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameScheduleFieldsTest {
    private val mapper = JacksonConfig().configureGameMapping()

    @Test
    fun scheduleFieldsDeserializeWhenPresent() {
        val game =
            mapper.readValue(
                gameJson(
                    "\"game_day\": \"SATURDAY\", " +
                        "\"time_slot\": \"PRIMETIME\", " +
                        "\"weather_condition\": \"HEAVY_SNOW\", " +
                        "\"temperature_f\": 24, " +
                        "\"wind_mph\": 12, " +
                        "\"weather_overridden\": true",
                ),
                Game::class.java,
            )

        assertEquals(GameDay.SATURDAY, game.gameDay)
        assertEquals(TimeSlot.PRIMETIME, game.timeSlot)
        assertEquals(WeatherCondition.HEAVY_SNOW, game.weatherCondition)
        assertEquals(24, game.temperatureF)
        assertEquals(12, game.windMph)
        assertEquals(true, game.weatherOverridden)
    }

    @Test
    fun missingScheduleFieldsDeserializeToNull() {
        val game = mapper.readValue(gameJson(), Game::class.java)

        assertNull(game.gameDay)
        assertNull(game.timeSlot)
        assertNull(game.weatherCondition)
        assertNull(game.temperatureF)
        assertNull(game.windMph)
        assertEquals(false, game.weatherOverridden)
    }

    @Test
    fun nullScheduleFieldsDeserializeToNull() {
        val game =
            mapper.readValue(
                gameJson(
                    "\"game_day\": null, " +
                        "\"time_slot\": null, " +
                        "\"weather_condition\": null, " +
                        "\"temperature_f\": null, " +
                        "\"wind_mph\": null, " +
                        "\"weather_overridden\": false",
                ),
                Game::class.java,
            )

        assertNull(game.gameDay)
        assertNull(game.timeSlot)
        assertNull(game.weatherCondition)
        assertNull(game.temperatureF)
        assertNull(game.windMph)
        assertEquals(false, game.weatherOverridden)
    }

    @Test
    fun unknownScheduleValuesDeserializeToNullWithoutThrowing() {
        val game =
            mapper.readValue(
                gameJson(
                    "\"game_day\": \"MONDAY\", " +
                        "\"time_slot\": \"MIDDAY\", " +
                        "\"weather_condition\": \"MONSOON\", " +
                        "\"temperature_f\": 24, " +
                        "\"wind_mph\": 12, " +
                        "\"weather_overridden\": true",
                ),
                Game::class.java,
            )

        assertNull(game.gameDay)
        assertNull(game.timeSlot)
        assertNull(game.weatherCondition)
        assertEquals(24, game.temperatureF)
        assertEquals(12, game.windMph)
        assertEquals(true, game.weatherOverridden)
    }

    private fun gameJson(vararg extraFields: String): String {
        val base =
            """
            "game_id": 7, "home_team": "Texas", "away_team": "Oklahoma", "home_coaches": ["Coach A"], "away_coaches": ["Coach B"],
            "home_coach_discord_ids": ["111"], "away_coach_discord_ids": ["222"], "home_score": 10, "away_score": 7,
            "possession": "HOME", "quarter": 1, "clock": "15:00", "ball_location": 25, "down": 1, "yards_to_go": 10,
            "waiting_on": "AWAY", "num_plays": 3, "home_timeouts": 3, "away_timeouts": 3,
            "home_platform": "DISCORD", "away_platform": "DISCORD", "clock_stopped": false,
            "close_game": false, "close_game_pinged": false, "upset_alert": false, "upset_alert_pinged": false
            """.trimIndent()
        val extras = extraFields.joinToString(", ")
        return if (extras.isEmpty()) "{$base}" else "{$base, $extras}"
    }
}
