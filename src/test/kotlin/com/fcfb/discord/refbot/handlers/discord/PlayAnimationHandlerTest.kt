package com.fcfb.discord.refbot.handlers.discord

import com.fcfb.discord.refbot.api.game.PlayAnimationClient
import com.fcfb.discord.refbot.model.domain.Play
import com.fcfb.discord.refbot.model.enums.team.TeamSide
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayAnimationHandlerTest {
    private val playAnimationClient = mockk<PlayAnimationClient>()
    private val handler = PlayAnimationHandler(playAnimationClient)

    @Test
    fun downloadPlayAnimationWritesToSeparateTempFilesPerCall() =
        runTest {
            coEvery { playAnimationClient.getPlayAnimationByPlayId(PLAY.playId) } returns byteArrayOf(1, 2, 3)

            val firstPath = handler.downloadPlayAnimation(PLAY)
            val secondPath = handler.downloadPlayAnimation(PLAY)

            assertNotNull(firstPath)
            assertNotNull(secondPath)
            assertNotEquals(File(firstPath).absolutePath, File(secondPath).absolutePath)
            assertTrue(File(firstPath).absolutePath.startsWith(System.getProperty("java.io.tmpdir")))
            assertTrue(byteArrayOf(1, 2, 3).contentEquals(File(firstPath).readBytes()))
            assertTrue(byteArrayOf(1, 2, 3).contentEquals(File(secondPath).readBytes()))
            File(firstPath).delete()
            File(secondPath).delete()
        }

    @Test
    fun downloadPlayAnimationReturnsNullWhenThereIsNoAnimation() =
        runTest {
            coEvery { playAnimationClient.getPlayAnimationByPlayId(PLAY.playId) } returns null

            assertNull(handler.downloadPlayAnimation(PLAY))
        }

    companion object {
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
