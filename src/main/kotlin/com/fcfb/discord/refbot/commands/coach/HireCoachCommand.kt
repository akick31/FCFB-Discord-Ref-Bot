package com.fcfb.discord.refbot.commands.coach

import com.fcfb.discord.refbot.api.team.TeamClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.enums.user.CoachPosition
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.interaction.string
import dev.kord.rest.builder.interaction.user

class HireCoachCommand(
    private val teamClient: TeamClient,
) : Command {
    override val name = "hire_coach"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Hire a coach for a team",
        ) {
            user("coach", "Coach") {
                required = true
            }
            string("team", "Team") {
                required = true
            }
            string("position", "Position Hiring For") {
                required = true
                mutableListOf(
                    choice("Head Coach", "Head Coach"),
                    choice("Offensive Coordinator", "Offensive Coordinator"),
                    choice("Defensive Coordinator", "Defensive Coordinator"),
                )
            }
        }
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        val command = interaction.command
        Logger.info("${interaction.user.username} is hiring a new coach for ${command.options["team"]!!.value}")
        val response = interaction.deferPublicResponse()

        val coach = command.users["coach"]!!
        val team = command.options["team"]!!.value.toString()
        val positionString = command.options["position"]!!.value.toString()

        val position =
            when (positionString) {
                "Head Coach" -> {
                    CoachPosition.HEAD_COACH
                }
                "Offensive Coordinator" -> {
                    CoachPosition.OFFENSIVE_COORDINATOR
                }
                else -> {
                    CoachPosition.DEFENSIVE_COORDINATOR
                }
            }

        val apiResponse = teamClient.hireCoach(team, coach.id.value.toString(), position, interaction.user.username)
        if (apiResponse.keys.firstOrNull() == null) {
            response.respond { this.content = apiResponse.values.firstOrNull() ?: "Could not determine error" }
            return
        }
        val updatedTeam = apiResponse.keys.firstOrNull()
        if (updatedTeam == null) {
            response.respond { this.content = "Team hire failed!" }
            Logger.error("${interaction.user.username} failed to hire a new coach for ${command.options["team"]!!.value}")
        } else {
            response.respond { this.content = "Hired ${coach.username} for $team" }
            Logger.info("${interaction.user.username} successfully hired a new coach for ${command.options["team"]!!.value}")
        }
    }
}
