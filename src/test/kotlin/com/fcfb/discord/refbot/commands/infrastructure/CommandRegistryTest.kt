package com.fcfb.discord.refbot.commands.infrastructure

import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.core.Kord
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CommandRegistryTest {
    private val userClient: FCFBUserClient = mockk()

    @Test
    fun duplicateCommandNamesFailStartup() {
        val commands = listOf(TestCommand("score_chart"), TestCommand("score_chart"))

        val exception =
            assertFailsWith<IllegalArgumentException> {
                CommandRegistry(userClient, commands)
            }
        assertEquals("Duplicate command names: score_chart", exception.message)
    }

    @Test
    fun uniqueCommandNamesDoNotFailStartup() {
        CommandRegistry(userClient, listOf(TestCommand("a"), TestCommand("b")))
    }
}

private class TestCommand(private val commandName: String) : Command {
    override val name: String = commandName

    override suspend fun register(client: Kord) {
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
    }
}
