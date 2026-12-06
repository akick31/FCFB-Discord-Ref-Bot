package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.ScorebugClient
import com.fcfb.discord.refbot.exception.GameMessageFailedException
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.play.ActualResult
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import com.fcfb.discord.refbot.utils.system.SystemUtils
import dev.kord.common.entity.optional.Optional
import dev.kord.core.Kord
import dev.kord.core.cache.data.EmbedData
import dev.kord.core.cache.data.EmbedImageData
import dev.kord.core.entity.Message
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import java.io.File
import java.io.IOException
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DiscordMessageHandlerPlayOutcomeCleanupTest {
    private val gameClient = mockk<GameClient>()
    private val scorebugClient = mockk<ScorebugClient>()
    private val commissionerNotificationHandler = mockk<CommissionerNotificationHandler>()
    private val gameDescriptionUtils = mockk<GameDescriptionUtils>()
    private val systemUtils = SystemUtils()
    private val textChannelThreadHandler = mockk<TextChannelThreadHandler>()
    private val messageSender = mockk<DiscordMessageSender>()
    private val contentBuilder = mockk<GameMessageContentBuilder>()
    private val scorePoster = mockk<GameScorePoster>()

    private val handler =
        DiscordMessageHandler(
            gameClient,
            scorebugClient,
            commissionerNotificationHandler,
            gameDescriptionUtils,
            systemUtils,
            textChannelThreadHandler,
            messageSender,
            contentBuilder,
            scorePoster,
        )

    @BeforeTest
    fun setUp() {
        every { messageSender.discardAnimation(any()) } just Runs
    }

    @Test
    fun scorebugAndAnimationAreDiscardedWhenAnimatedPostFailsAndFallbackSucceeds() =
        runTest {
            val animationFile = File.createTempFile("test_animation", ".gif")
            val scorebugFile = File.createTempFile("test_scorebug", ".png")
            try {
                val message = mockk<Message>(relaxed = true)
                val embed = embedWithImage(scorebugFile.path)
                coEvery { contentBuilder.createGameMessage(any(), any(), any(), any(), any(), any()) } returns
                    Pair(Pair("result content", embed), emptyList())
                coEvery { messageSender.sendMessageWithAnimation(message, "result content", animationFile.path, embed) } answers {
                    throw IOException("boom")
                }
                coEvery { messageSender.sendMessageFromMessageObject(message, "result content", embed) } returns message

                handler.sendPlayOutcomeMessage(mockk<Kord>(relaxed = true), GAME, PLAY, message, animationFile.path, "")

                verify(exactly = 1) { messageSender.discardAnimation(animationFile.path) }
                verify(exactly = 1) { messageSender.discardAnimation(scorebugFile.path) }
            } finally {
                animationFile.delete()
                scorebugFile.delete()
            }
        }

    @Test
    fun scorebugAndAnimationAreDiscardedAfterSuccessfulAnimatedPost() =
        runTest {
            val animationFile = File.createTempFile("test_animation", ".gif")
            val scorebugFile = File.createTempFile("test_scorebug", ".png")
            try {
                val message = mockk<Message>(relaxed = true)
                val embed = embedWithImage(scorebugFile.path)
                coEvery { contentBuilder.createGameMessage(any(), any(), any(), any(), any(), any()) } returns
                    Pair(Pair("result content", embed), emptyList())
                coEvery { messageSender.sendMessageWithAnimation(message, "result content", animationFile.path, embed) } answers {
                    message
                }

                handler.sendPlayOutcomeMessage(mockk<Kord>(relaxed = true), GAME, PLAY, message, animationFile.path, "")

                verify(exactly = 1) { messageSender.discardAnimation(animationFile.path) }
                verify(exactly = 1) { messageSender.discardAnimation(scorebugFile.path) }
                coVerify(exactly = 0) { messageSender.sendMessageFromMessageObject(any(), any(), any()) }
            } finally {
                animationFile.delete()
                scorebugFile.delete()
            }
        }

    @Test
    fun animationIsDiscardedWhenEarlyBranchExhaustsRetries() =
        runTest {
            val animationFile = File.createTempFile("test_animation", ".gif")
            try {
                var thrown: Throwable? = null
                try {
                    handler.sendPlayOutcomeMessage(mockk<Kord>(relaxed = true), GAME, PLAY, null, animationFile.path, "")
                } catch (e: GameMessageFailedException) {
                    thrown = e
                }
                assertNotNull(thrown)

                verify(exactly = 1) { messageSender.discardAnimation(animationFile.path) }
            } finally {
                animationFile.delete()
            }
        }

    @Test
    fun earlyBranchPostSucceedsWithoutHandlerLevelDiscards() =
        runTest {
            val scorebugFile = File.createTempFile("test_scorebug", ".png")
            try {
                val message = mockk<Message>(relaxed = true)
                val embed = embedWithImage(scorebugFile.path)
                coEvery { contentBuilder.createGameMessage(any(), any(), any(), any(), any(), any()) } returns
                    Pair(Pair("result content", embed), emptyList())
                coEvery { messageSender.sendMessageFromMessageObject(message, "result content", embed) } returns message

                val posted =
                    handler.sendPlayOutcomeMessage(mockk<Kord>(relaxed = true), GAME, PLAY, message, null, "")

                assertTrue(posted === message)
                verify(exactly = 0) { messageSender.discardAnimation(any()) }
            } finally {
                scorebugFile.delete()
            }
        }

    private fun embedWithImage(imagePath: String): EmbedData =
        EmbedData(
            title = Optional.Value("title"),
            description = Optional.Value("description"),
            image = Optional.Value(EmbedImageData(url = Optional.Value(imagePath))),
        )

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
                offensiveNumber = null,
                defensiveSubmitter = null,
                defensiveSubmitterId = null,
                offensiveSubmitter = null,
                offensiveSubmitterId = null,
                playCall = null,
                result = null,
                difference = null,
                actualResult = ActualResult.TOUCHDOWN,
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
