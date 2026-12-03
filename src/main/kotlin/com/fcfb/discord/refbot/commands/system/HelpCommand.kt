package com.fcfb.discord.refbot.commands.system

import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction

class HelpCommand : Command {
    override val name = "help"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Shows help info and commands",
        )
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        Logger.info("${interaction.user.username} is calling the help command")
        val response = interaction.deferEphemeralResponse()
        var message =
            "Welcome to the FCFB Discord Ref Bot! Here are the available commands:\n" +
                "`/help` - Display this help message\n" +
                "`/start_scrimmage` - Start a new game as a scrimmage\n" +
                "`/generate_dog_report` - Show Delay of Game counts by team\n"
        if (userRole != UserRole.USER) {
            message += "\n" +
                "`/start_game` - Start a new game\n" +
                "`/hire_coach` - Assign coach to a new team\n" +
                "`/delete_game` - Delete the current game\n" +
                "`/end_game` - End the current game\n"
        }
        response.respond { this.content = message }
    }
}
