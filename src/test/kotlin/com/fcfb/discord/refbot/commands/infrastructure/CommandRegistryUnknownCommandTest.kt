package com.fcfb.discord.refbot.commands.infrastructure

import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.commands.game.FakeDiscordRest
import com.fcfb.discord.refbot.commands.game.isEphemeral
import com.fcfb.discord.refbot.commands.game.valueOrNull
import com.fcfb.discord.refbot.model.domain.FCFBUser
import com.fcfb.discord.refbot.model.enums.user.CoachPosition
import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.optional.Optional
import dev.kord.core.cache.data.ApplicationInteractionData
import dev.kord.core.entity.User
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.entity.interaction.InteractionCommand
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CommandRegistryUnknownCommandTest {
    @Test
    fun unregisteredPermittedCommandRepliesEphemeralUnknownCommand() =
        runTest {
            val userClient = mockk<FCFBUserClient>()
            coEvery { userClient.getUserByDiscordId("1") } returns mapOf(user() to null)

            val interaction = mockk<ChatInputCommandInteraction>()
            val command = mockk<InteractionCommand>()
            every { interaction.command } returns command
            val data = mockk<ApplicationInteractionData>()
            every { command.data } returns data
            every { data.name } returns Optional("ping")
            val user = mockk<User>()
            every { user.id } returns Snowflake(1)
            every { user.username } returns "tester"
            every { interaction.user } returns user

            val rest = FakeDiscordRest()
            rest.bindInteraction(interaction)

            // "ping" is allowed for UserRole.USER, but the registry has no registered commands,
            // so the lookup misses and the interaction would otherwise die silently.
            val registry = CommandRegistry(userClient, emptyList())

            registry.executeCommand(interaction)

            assertEquals(1, rest.createResponseRequests.size)
            val request = rest.createResponseRequests.single()
            assertEquals("Unknown command `ping`.", request.request.data.valueOrNull()?.content?.valueOrNull())
            assertTrue(request.isEphemeral(), "unknown-command reply should be ephemeral")
        }

    private fun user(): FCFBUser =
        FCFBUser(
            username = "tester",
            coachName = "Coach",
            discordTag = "tester#0001",
            discordId = "1",
            position = CoachPosition.RETIRED,
            role = UserRole.USER,
            offensivePlaybook = null,
            defensivePlaybook = null,
        )
}
