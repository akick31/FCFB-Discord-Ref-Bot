package com.fcfb.discord.refbot.commands.infrastructure

import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import kotlinx.coroutines.slf4j.MDCContext
import kotlinx.coroutines.withContext
import org.slf4j.MDC

class CommandRegistry(
    private val fcfbUserClient: FCFBUserClient,
    private val commands: List<Command>,
) {
    private val commandMap =
        commands
            .groupBy { it.name }
            .also { grouped ->
                val duplicates = grouped.filterValues { it.size > 1 }.keys.sorted()
                require(duplicates.isEmpty()) { "Duplicate command names: ${duplicates.joinToString(", ")}" }
            }
            .mapValues { (_, group) -> group.first() }

    suspend fun registerCommands(client: Kord) {
        commands.forEach { it.register(client) }
    }

    suspend fun executeCommand(interaction: ChatInputCommandInteraction) {
        val commandName = interaction.command.data.name.value
        MDC.put("interaction_id", interaction.id.toString())
        MDC.put("command", commandName ?: "unknown")
        try {
            withContext(MDCContext()) {
                val (user, lookupError) =
                    try {
                        val entry = fcfbUserClient.getUserByDiscordId(interaction.user.id.toString()).entries.first()
                        entry.key to entry.value
                    } catch (e: Exception) {
                        null to (e.message ?: "Unknown error resolving user role")
                    }

                if (lookupError != null) {
                    Logger.error(
                        "Failed to resolve role for ${interaction.user.username} (${interaction.user.id}) " +
                            "while executing `$commandName`: $lookupError",
                    )
                }

                val userRole = user?.role ?: UserRole.USER

                if (!hasPermission(userRole, commandName ?: "")) {
                    val message =
                        if (lookupError != null) {
                            "Could not verify your permissions right now due to a backend error. Please try again shortly."
                        } else {
                            "You do not have permission to execute the command `$commandName`."
                        }
                    interaction.deferPublicResponse().respond { content = message }
                    Logger.error("${interaction.user.username} tried to execute `$commandName` without permission")
                    return@withContext
                }

                val command = commandMap[commandName]
                if (command == null) {
                    Logger.error("Received dispatch for unregistered command `$commandName`; ignoring")
                    interaction.respondEphemeral { content = "Unknown command `$commandName`." }
                } else {
                    command.execute(interaction, userRole)
                }
            }
        } finally {
            MDC.remove("interaction_id")
            MDC.remove("command")
        }
    }
}
