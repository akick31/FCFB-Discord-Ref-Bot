package com.fcfb.discord.refbot.commands.infrastructure

import com.fcfb.discord.refbot.model.enums.user.UserRole
import dev.kord.core.Kord
import dev.kord.core.entity.interaction.ChatInputCommandInteraction

interface Command {
    val name: String

    suspend fun register(client: Kord)

    suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    )
}
