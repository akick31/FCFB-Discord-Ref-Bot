package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.PlayClient
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageHandler
import com.fcfb.discord.refbot.handlers.discord.PlayAnimationHandler
import com.fcfb.discord.refbot.model.domain.Game
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.game.GameDay
import com.fcfb.discord.refbot.model.enums.game.TimeSlot
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition
import com.fcfb.discord.refbot.model.enums.system.Platform
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.common.entity.Snowflake
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.entity.User
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PreviousPlayCommandErrorReplyTest {
    private val gameClient = mockk<GameClient>()
    private val playClient = mockk<PlayClient>()
    private val discordMessageHandler = mockk<DiscordMessageHandler>()
    private val playAnimationHandler = mockk<PlayAnimationHandler>()
    private val interaction = mockk<ChatInputCommandInteraction>()
    private val user = mockk<User>()
    private val response = mockk<DeferredPublicMessageInteractionResponseBehavior>()

    private val command =
        PreviousPlayCommand(gameClient, playClient, discordMessageHandler, playAnimationHandler)

    @Test
    fun failedPostRepliesFixedErrorWithoutExceptionText() =
        runTest {
            val rest = FakeDiscordRest()
            rest.bindResponse(response)
            rest.bindInteraction(interaction)
            every { interaction.channelId } returns Snowflake(1)
            every { interaction.user } returns user
            every { user.username } returns "tester"
            coEvery { interaction.deferPublicResponse() } returns response
            coEvery { gameClient.getGameByPlatformId("1") } returns mapOf(GAME to null)
            coEvery { playClient.getPreviousPlay(GAME.gameId) } returns mapOf(PLAY to null)
            coEvery { playAnimationHandler.downloadPlayAnimation(PLAY) } returns null
            coEvery {
                discordMessageHandler.sendPlayOutcomeMessage(rest.kord, GAME, PLAY, any(), null)
            } answers {
                throw IllegalStateException("boom: internal connection detail 42")
            }

            command.execute(interaction, UserRole.ADMIN)

            assertEquals(
                listOf("Previous play result:", "Error: Failed to post previous play. Please try again."),
                rest.modifyResponseRequests.map { it.request.content.valueOrNull() },
            )
            assertFalse(rest.modifyResponseRequests.any { it.request.content.valueOrNull()?.contains("boom") == true })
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
