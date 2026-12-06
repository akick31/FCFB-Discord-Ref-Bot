package com.fcfb.discord.refbot.handlers.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.PlayClient
import com.fcfb.discord.refbot.handlers.discord.CloseGameAlertHandler
import com.fcfb.discord.refbot.handlers.discord.CoinTossMessageHandler
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageHandler
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageSender
import com.fcfb.discord.refbot.handlers.discord.PlayAnimationHandler
import com.fcfb.discord.refbot.handlers.discord.RedZoneChannelHandler
import com.fcfb.discord.refbot.handlers.discord.TextChannelThreadHandler
import com.fcfb.discord.refbot.handlers.system.ErrorHandler
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.play.PlayCall
import com.fcfb.discord.refbot.model.enums.play.RunoffType
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.utils.game.GameUtils
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.User
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class GameHandlerRecoveryTest {
    private val gameClient = mockk<GameClient>()
    private val playClient = mockk<PlayClient>()
    private val discordMessageHandler = mockk<DiscordMessageHandler>(relaxed = true)
    private val coinTossMessageHandler = mockk<CoinTossMessageHandler>(relaxed = true)
    private val textChannelThreadHandler = mockk<TextChannelThreadHandler>(relaxed = true)
    private val closeGameAlertHandler = mockk<CloseGameAlertHandler>(relaxed = true)
    private val redZoneChannelHandler = mockk<RedZoneChannelHandler>(relaxed = true)
    private val playAnimationHandler = mockk<PlayAnimationHandler>(relaxed = true)
    private val messageSender = mockk<DiscordMessageSender>()
    private val errorHandler = ErrorHandler(messageSender)
    private val gameUtils = mockk<GameUtils>()

    private val client = mockk<Kord>(relaxed = true)
    private val message = mockk<Message>(relaxed = true)
    private val referencedMessage = mockk<Message>(relaxed = true)
    private val author = mockk<User>()

    private val handler =
        GameHandler(
            discordMessageHandler,
            coinTossMessageHandler,
            textChannelThreadHandler,
            gameClient,
            playClient,
            gameUtils,
            closeGameAlertHandler,
            redZoneChannelHandler,
            playAnimationHandler,
            errorHandler,
            messageSender,
        )

    @BeforeTest
    fun setUp() {
        every { message.referencedMessage } returns referencedMessage
        every { referencedMessage.id } returns Snowflake(55)
        every { message.author } returns author
        every { author.username } returns "CoachA"
        every { author.id } returns Snowflake(100)
        coEvery { gameClient.getGameByRequestMessageId("55") } returns mapOf(GAME to null)
        every { gameUtils.isPreGameBeforeCoinToss(GAME) } returns false
        every { gameUtils.isPreGameAfterCoinToss(GAME) } returns false
        every { gameUtils.isOvertimeBeforeCoinToss(GAME) } returns false
        every { gameUtils.isOvertimeAfterCoinToss(GAME) } returns false
        every { gameUtils.isGameWaitingOnUser(GAME, message) } returns true
        every { gameUtils.isWaitingOnDefensiveNumber(GAME, message) } returns false
        every { gameUtils.isWaitingOnOffensiveNumber(GAME, message) } returns true
        every { gameUtils.parsePlayCallFromMessage(GAME, message) } returns PlayCall.RUN
        every { gameUtils.parseValidNumberFromMessage(message) } returns 1
        every { gameUtils.parseRunoffTypeFromMessage(GAME, message) } returns RunoffType.NORMAL
        every { gameUtils.parseTimeoutFromMessage(message) } returns false
    }

    @Test
    fun rejectedSubmissionRepliesWithBackendErrorWithoutRepostingPreviousPlay() =
        runTest {
            coEvery {
                playClient.submitOffensiveNumber(GAME.gameId, "CoachA", "100", 1, PlayCall.RUN, RunoffType.NORMAL, false)
            } returns mapOf(null to "The game is not waiting on the offensive number")
            val replies = mutableListOf<String>()
            coEvery { messageSender.sendMessageFromMessageObject(any(), capture(replies), any()) } returns
                mockk<Message>(relaxed = true)

            handler.handleGameLogic(client, message)

            assertEquals(listOf("The game is not waiting on the offensive number"), replies)
            coVerify(exactly = 0) { gameClient.getGameByGameId(any()) }
            coVerify(exactly = 0) { playClient.getPreviousPlay(any()) }
            coVerify(exactly = 0) { discordMessageHandler.sendPlayOutcomeMessage(any(), any(), any(), any(), any(), any()) }
        }

    @Test
    fun emptySubmissionRepostsPreviousPlayWhenCurrentPlayAdvanced() =
        runTest {
            coEvery {
                playClient.submitOffensiveNumber(GAME.gameId, "CoachA", "100", 1, PlayCall.RUN, RunoffType.NORMAL, false)
            } returns emptyMap()
            coEvery { gameClient.getGameByGameId(GAME.gameId.toString()) } returns mapOf(ADVANCED_GAME to null)
            coEvery { playClient.getPreviousPlay(GAME.gameId) } returns mapOf(PLAY to null)
            coEvery { playAnimationHandler.downloadPlayAnimation(PLAY) } returns "/tmp/test.gif"
            coEvery { discordMessageHandler.buildCoachPingMentions(client, ADVANCED_GAME) } returns ""

            handler.handleGameLogic(client, message)

            coVerify(exactly = 1) {
                discordMessageHandler.sendPlayOutcomeMessage(client, ADVANCED_GAME, PLAY, message, "/tmp/test.gif", "")
            }
            coVerify(exactly = 0) { messageSender.sendMessageFromMessageObject(any(), any(), any()) }
        }

    @Test
    fun emptySubmissionWithoutAdvancementRepliesCouldNotDetermineError() =
        runTest {
            coEvery {
                playClient.submitOffensiveNumber(GAME.gameId, "CoachA", "100", 1, PlayCall.RUN, RunoffType.NORMAL, false)
            } returns emptyMap()
            coEvery { gameClient.getGameByGameId(GAME.gameId.toString()) } returns mapOf(GAME to null)
            val replies = mutableListOf<String>()
            coEvery { messageSender.sendMessageFromMessageObject(any(), capture(replies), any()) } returns
                mockk<Message>(relaxed = true)

            handler.handleGameLogic(client, message)

            assertEquals(listOf("Could not determine error"), replies)
            coVerify(exactly = 0) { playClient.getPreviousPlay(any()) }
            coVerify(exactly = 0) { discordMessageHandler.sendPlayOutcomeMessage(any(), any(), any(), any(), any(), any()) }
        }

    companion object {
        private val GAME =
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
                gameDay = GameDay.SATURDAY,
                timeSlot = TimeSlot.PRIMETIME,
                weatherCondition = WeatherCondition.HEAVY_SNOW,
                temperatureF = 24,
                windMph = 12,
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
                homePlatformId = null,
                awayPlatform = Platform.DISCORD,
                awayPlatformId = null,
                lastMessageTimestamp = null,
                gameTimer = null,
                gameWarning = null,
                currentPlayType = null,
                currentPlayId = 5,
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

        private val ADVANCED_GAME = GAME.copy(currentPlayId = 6)

        private val PLAY =
            Play(
                playId = 123,
                gameId = 7,
                playNumber = 5,
                homeScore = 10,
                awayScore = 7,
                quarter = 1,
                clock = 900,
                ballLocation = 25,
                possession = TeamSide.HOME,
                down = 1,
                yardsToGo = 10,
                defensiveNumber = null,
                offensiveNumber = "1",
                defensiveSubmitter = null,
                defensiveSubmitterId = null,
                offensiveSubmitter = "CoachA",
                offensiveSubmitterId = "100",
                playCall = PlayCall.RUN,
                result = null,
                difference = null,
                actualResult = null,
                yards = 0,
                playTime = 0,
                runoffTime = 0,
                winProbability = null,
                winProbabilityAdded = null,
                homeTeam = "Texas",
                awayTeam = "Oklahoma",
                timeoutUsed = null,
                offensiveTimeoutCalled = null,
                defensiveTimeoutCalled = null,
                homeTimeouts = 3,
                awayTimeouts = 3,
                playFinished = true,
                offensiveResponseSpeed = null,
                defensiveResponseSpeed = null,
            )
    }
}
