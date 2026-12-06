package com.fcfb.discord.refbot.model.domain

import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide

/**
 * Shared wire fixture for the GameClient HTTP tests that parse a full game object. Kept in one
 * place so a new backend field breaks the fixture once instead of silently in every client test.
 */
const val GAME_JSON =
    """{
        "game_id":7,"home_team":"Texas","away_team":"Oklahoma",
        "home_coaches":[],"away_coaches":[],"home_coach_discord_ids":[],"away_coach_discord_ids":[],
        "home_score":0,"away_score":0,"possession":"HOME","quarter":1,"clock":"7:00",
        "ball_location":35,"down":1,"yards_to_go":10,"waiting_on":"AWAY","num_plays":0,
        "home_timeouts":3,"away_timeouts":3,"home_platform":"DISCORD","away_platform":"DISCORD",
        "coin_toss_winner":"HOME","coin_toss_choice":"RECEIVE",
        "overtime_coin_toss_winner":"AWAY","overtime_coin_toss_choice":"DEFENSE",
        "game_status":"OVERTIME","clock_stopped":false,"close_game":false,"close_game_pinged":false
    }"""

fun testGame(
    gameDay: GameDay? = null,
    timeSlot: TimeSlot? = null,
    weatherCondition: WeatherCondition? = null,
    temperatureF: Int? = null,
    windMph: Int? = null,
    homePlatformId: String? = null,
): Game =
    Game(
        gameId = 7,
        homeTeam = "Texas",
        awayTeam = "Oklahoma",
        homeCoaches = emptyList(),
        awayCoaches = emptyList(),
        homeCoachDiscordIds = emptyList(),
        awayCoachDiscordIds = emptyList(),
        homeOffensivePlaybook = null,
        awayOffensivePlaybook = null,
        homeDefensivePlaybook = null,
        awayDefensivePlaybook = null,
        homeScore = 10,
        awayScore = 7,
        possession = TeamSide.HOME,
        quarter = 1,
        clock = "15:00",
        ballLocation = 25,
        down = 1,
        yardsToGo = 10,
        tvChannel = null,
        gameDay = gameDay,
        timeSlot = timeSlot,
        weatherCondition = weatherCondition,
        temperatureF = temperatureF,
        windMph = windMph,
        startTime = null,
        location = null,
        homeTeamRank = null,
        homeWins = null,
        homeLosses = null,
        awayTeamRank = null,
        awayWins = null,
        awayLosses = null,
        subdivision = null,
        timestamp = null,
        winProbability = null,
        season = null,
        week = null,
        waitingOn = TeamSide.AWAY,
        numPlays = 3,
        homeTimeouts = 3,
        awayTimeouts = 3,
        coinTossWinner = null,
        coinTossChoice = null,
        overtimeCoinTossWinner = null,
        overtimeCoinTossChoice = null,
        homePlatform = Platform.DISCORD,
        homePlatformId = homePlatformId,
        awayPlatform = Platform.DISCORD,
        awayPlatformId = null,
        lastMessageTimestamp = null,
        gameTimer = null,
        gameWarning = null,
        currentPlayType = null,
        currentPlayId = null,
        clockStopped = false,
        requestMessageId = null,
        gameStatus = null,
        gameType = null,
        gameMode = null,
        overtimeHalf = null,
        closeGame = false,
        closeGamePinged = false,
        homeVegasSpread = null,
        awayVegasSpread = null,
        postseasonGameLogo = null,
        postseasonGameName = null,
    )
