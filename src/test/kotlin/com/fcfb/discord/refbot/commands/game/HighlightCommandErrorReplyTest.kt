package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.PlayClient
import com.fcfb.discord.refbot.handlers.discord.PlayAnimationHandler
import com.fcfb.discord.refbot.handlers.system.FileHandler
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.common.entity.DiscordMessage
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.entity.User
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.json.request.MultipartInteractionResponseModifyRequest
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class HighlightCommandErrorReplyTest {
    private val gameClient = mockk<GameClient>()
    private val playClient = mockk<PlayClient>()
    private val playAnimationHandler = mockk<PlayAnimationHandler>()
    private val fileHandler = FileHandler()
    private val interaction = mockk<ChatInputCommandInteraction>()
    private val user = mockk<User>()
    private val response = mockk<DeferredPublicMessageInteractionResponseBehavior>()
    private val animationFile = File.createTempFile("highlight_test_animation", ".gif")

    private val command =
        HighlightCommand(gameClient, playClient, playAnimationHandler, fileHandler)

    @BeforeTest
    fun setUp() {
        every { interaction.channelId } returns Snowflake(1)
        every { interaction.user } returns user
        every { user.username } returns "tester"
        coEvery { interaction.deferPublicResponse() } returns response
        coEvery { gameClient.getGameByPlatformId("1") } returns mapOf(GAME to null)
        coEvery { playClient.getPreviousPlay(GAME.gameId) } returns mapOf(PLAY to null)
        coEvery { playAnimationHandler.downloadPlayAnimation(PLAY) } returns animationFile.path
    }

    @AfterTest
    fun tearDown() {
        animationFile.delete()
    }

    @Test
    fun failedPostRepliesFixedErrorWithoutExceptionTextAndDeletesAnimation() =
        runTest {
            val rest = FakeDiscordRest()
            rest.bindResponse(response)
            var calls = 0
            coEvery {
                rest.interactionService.modifyInteractionResponse(
                    any(),
                    any(),
                    any<MultipartInteractionResponseModifyRequest>(),
                )
            } answers {
                calls++
                if (calls == 1) {
                    throw IllegalStateException("boom: internal connection detail 42")
                }
                rest.modifyResponseRequests += thirdArg<MultipartInteractionResponseModifyRequest>()
                mockk<DiscordMessage>(relaxed = true)
            }

            command.execute(interaction, UserRole.ADMIN)

            assertEquals(1, rest.modifyResponseRequests.size)
            assertEquals(
                "Error: Failed to post the highlight. Please try again.",
                rest.modifyResponseRequests.single().request.content.valueOrNull(),
            )
            assertFalse(rest.modifyResponseRequests.any { it.request.content.valueOrNull()?.contains("boom") == true })
            assertFalse(File(animationFile.path).exists())
        }

    @Test
    fun successfulPostDeletesAnimation() =
        runTest {
            val rest = FakeDiscordRest()
            rest.bindResponse(response)

            command.execute(interaction, UserRole.ADMIN)

            assertEquals(listOf(animationFile.name), rest.modifyResponseRequests.flatMap { it.files.map { file -> file.name } })
            assertFalse(File(animationFile.path).exists())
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
