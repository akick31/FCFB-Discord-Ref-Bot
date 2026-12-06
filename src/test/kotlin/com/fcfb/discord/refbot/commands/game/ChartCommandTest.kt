package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.handlers.system.FileHandler
import com.fcfb.discord.refbot.model.config.DiscordProperties
import com.fcfb.discord.refbot.model.domain.testGame
import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.common.entity.Snowflake
import dev.kord.core.Kord
import dev.kord.core.entity.channel.MessageChannel
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.entity.interaction.InteractionCommand
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assumptions
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChartCommandTest {
    private val gameClient = mockk<GameClient>()
    private val discordProperties =
        DiscordProperties(
            token = "token",
            guildId = "guild",
            gameChannelId = "game",
            postgameChannelId = "postgame",
            redzoneChannelId = "redzone",
            scoresChannelId = "scores",
            notificationChannelId = "notification",
            botId = "bot",
        )

    private fun commandWith(charts: List<ByteArray>) =
        TestChartCommand(
            chartClient = mockk(),
            gameClient = gameClient,
            discordProperties = discordProperties,
            fileHandler = FileHandler(),
            charts = charts,
        )

    private fun interactionWith(gameId: Long?): ChatInputCommandInteraction {
        val interaction = mockk<ChatInputCommandInteraction>()
        val commandData = mockk<InteractionCommand>()
        every { interaction.command } returns commandData
        every { commandData.integers } returns if (gameId != null) mapOf(ChartCommand.GAME_ID_OPTION to gameId) else emptyMap()
        every { commandData.strings } returns emptyMap()
        val channel = mockk<MessageChannel>()
        every { interaction.channel } returns channel
        every { channel.id } returns Snowflake(1)
        return interaction
    }

    @Test
    fun saveChartToFileWritesUniqueFilesPerCall() {
        val dir = Files.createTempDirectory("chart_test").toFile()
        try {
            val command = commandWith(emptyList())

            val first = command.saveChartToFile(byteArrayOf(1), "score_chart", 5, dir)
            val second = command.saveChartToFile(byteArrayOf(2), "score_chart", 5, dir)

            assertNotNull(first)
            assertNotNull(second)
            assertNotEquals(File(first).name, File(second).name)
            assertTrue(byteArrayOf(1).contentEquals(File(first).readBytes()))
            assertTrue(byteArrayOf(2).contentEquals(File(second).readBytes()))
        } finally {
            dir.walkTopDown().filter { it.isFile }.forEach { it.delete() }
            dir.delete()
        }
    }

    @Test
    fun saveChartToFileReturnsNullWhenImagesDirectoryCannotBeCreated() {
        val parentFile = File.createTempFile("chart_parent", null)
        try {
            val command = commandWith(emptyList())

            assertNull(command.saveChartToFile(byteArrayOf(1), "score_chart", 5, File(parentFile, "sub")))
        } finally {
            parentFile.delete()
        }
    }

    @Test
    fun saveChartToFileReturnsNullWhenWriteFails() {
        val parentFile = File.createTempFile("chart_parent", null)
        try {
            val command = commandWith(emptyList())

            assertNull(command.saveChartToFile(byteArrayOf(1), "score_chart", 5, parentFile))
        } finally {
            parentFile.delete()
        }
    }

    @Test
    fun chartSaveFailureRepliesSingleEphemeralErrorWithoutPostingCharts() =
        runTest {
            val imagesBlocker = File("images")
            Assumptions.assumeFalse(imagesBlocker.exists(), "an images entry already exists at the project root")
            assertTrue(imagesBlocker.createNewFile())
            try {
                val command = commandWith(listOf(byteArrayOf(1), byteArrayOf(2)))
                val interaction = interactionWith(5L)
                val rest = FakeDiscordRest()
                rest.bindInteraction(interaction)
                rest.bindChannel(interaction.channel)
                coEvery { gameClient.getGameByPlatformId("1") } returns emptyMap()

                command.execute(interaction, UserRole.ADMIN)

                assertEquals(1, rest.createResponseRequests.size)
                assertEquals(0, rest.createMessageRequests.size)
                val request = rest.createResponseRequests.single()
                assertEquals(
                    "**Error**: Failed to save test chart. Please try again.",
                    request.request.data.valueOrNull()?.content?.valueOrNull(),
                )
                assertTrue(request.isEphemeral())
            } finally {
                imagesBlocker.delete()
            }
        }

    @Test
    fun chartsArePostedThenFilesDeleted() =
        runTest {
            val imagesDir = File("images")
            val createdImagesDir = !imagesDir.exists()
            if (createdImagesDir) {
                assertTrue(imagesDir.mkdirs())
            }
            try {
                val command = commandWith(listOf(byteArrayOf(1), byteArrayOf(2)))
                val interaction = interactionWith(5L)
                val rest = FakeDiscordRest()
                rest.bindInteraction(interaction)
                rest.bindChannel(interaction.channel)
                coEvery { gameClient.getGameByPlatformId("1") } returns emptyMap()
                coEvery { gameClient.getGameByGameId("5") } returns emptyMap()

                command.execute(interaction, UserRole.ADMIN)

                assertEquals(
                    listOf("Game ID: 5"),
                    rest.createResponseRequests.map { it.request.data.valueOrNull()?.content?.valueOrNull() },
                )
                assertTrue(rest.createResponseRequests.single().files.single().name.matches(Regex("5_test_chart_1_[0-9a-f-]+\\.png")))
                assertEquals(listOf("Game ID: 5"), rest.createMessageRequests.map { it.request.content.valueOrNull() })
                assertTrue(rest.createMessageRequests.single().files.single().name.matches(Regex("5_test_chart_2_[0-9a-f-]+\\.png")))
                assertTrue(imagesDir.listFiles { _, name -> name.startsWith("5_test_chart_") }.orEmpty().isEmpty())
            } finally {
                if (createdImagesDir) {
                    imagesDir.delete()
                }
            }
        }

    @Test
    fun cancellationDuringExecutionPropagatesInsteadOfReplying() =
        runBlocking {
            coEvery { gameClient.getGameByPlatformId("1") } throws CancellationException("cancelled")

            val interaction = interactionWith(5L)
            val rest = FakeDiscordRest()
            rest.bindInteraction(interaction)
            rest.bindChannel(interaction.channel)

            val command = commandWith(listOf(byteArrayOf(1)))
            assertFailsWith<CancellationException> { command.execute(interaction, UserRole.ADMIN) }

            assertEquals(0, rest.createResponseRequests.size)
        }

    @Test
    fun foundGameLinksIncludeGameIdAndJumpUrl() =
        runTest {
            val imagesDir = File("images")
            val createdImagesDir = !imagesDir.exists()
            if (createdImagesDir) {
                assertTrue(imagesDir.mkdirs())
            }
            try {
                val command = commandWith(listOf(byteArrayOf(1)))
                val interaction = interactionWith(5L)
                val rest = FakeDiscordRest()
                rest.bindInteraction(interaction)
                rest.bindChannel(interaction.channel)
                coEvery { gameClient.getGameByPlatformId("1") } returns emptyMap()
                coEvery { gameClient.getGameByGameId("5") } returns mapOf(testGame(homePlatformId = "channel-9") to null)

                command.execute(interaction, UserRole.ADMIN)

                val content = rest.createResponseRequests.single().request.data.valueOrNull()?.content?.valueOrNull()
                assertEquals("Game ID: 5\nGame Details: https://discord.com/channels/guild/channel-9", content)
            } finally {
                if (createdImagesDir) {
                    imagesDir.delete()
                }
            }
        }

    @Test
    fun foundGameWithoutPlatformIdFallsBackToGameIdOnly() =
        runTest {
            val imagesDir = File("images")
            val createdImagesDir = !imagesDir.exists()
            if (createdImagesDir) {
                assertTrue(imagesDir.mkdirs())
            }
            try {
                val command = commandWith(listOf(byteArrayOf(1)))
                val interaction = interactionWith(5L)
                val rest = FakeDiscordRest()
                rest.bindInteraction(interaction)
                rest.bindChannel(interaction.channel)
                coEvery { gameClient.getGameByPlatformId("1") } returns emptyMap()
                coEvery { gameClient.getGameByGameId("5") } returns mapOf(testGame(homePlatformId = null) to null)

                command.execute(interaction, UserRole.ADMIN)

                val content = rest.createResponseRequests.single().request.data.valueOrNull()?.content?.valueOrNull()
                assertEquals("Game ID: 5", content)
            } finally {
                if (createdImagesDir) {
                    imagesDir.delete()
                }
            }
        }

    private class TestChartCommand(
        chartClient: ChartClient,
        gameClient: GameClient,
        discordProperties: DiscordProperties,
        fileHandler: FileHandler,
        private val charts: List<ByteArray>,
    ) : ChartCommand(chartClient, gameClient, discordProperties, fileHandler) {
        override val name = "test_chart"
        override val commandDescription = "test chart"
        override val chartLabel = "test chart"
        override val chartFilePrefix = "test_chart"

        override suspend fun register(client: Kord) {
        }

        override suspend fun fetchCharts(
            gameId: Int?,
            firstTeam: String?,
            secondTeam: String?,
            season: Int?,
        ): List<ByteArray> = charts
    }
}
