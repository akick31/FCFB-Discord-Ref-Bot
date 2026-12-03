package com.fcfb.discord.refbot.commands.game

import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.model.dto.PollingConfig
import com.fcfb.discord.refbot.model.enums.user.UserRole
import com.fcfb.discord.refbot.utils.polling.GameWeekPollingUtils
import com.fcfb.discord.refbot.utils.system.Logger
import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.builder.interaction.string

class RetryWeekCommand(
    private val gameClient: GameClient,
) : Command {
    override val name = "retry_week"

    override suspend fun register(client: Kord) {
        client.createGlobalChatInputCommand(
            name,
            "Retry failed games from a previous start_week job",
        ) {
            string("job_id", "The job ID from the original start_week command") {
                required = true
            }
        }
    }

    override suspend fun execute(
        interaction: ChatInputCommandInteraction,
        userRole: UserRole,
    ) {
        val command = interaction.command
        val jobId = command.options["job_id"]!!.value.toString()

        Logger.info("${interaction.user.username} is retrying failed games for job $jobId")
        val response = interaction.deferPublicResponse()

        response.respond {
            this.content = "Retrying failed games for job `$jobId`..."
        }

        try {
            val retryResult = gameClient.retryFailedGames(jobId)
            val newJobId = retryResult.keys.firstOrNull()
            val error = retryResult.values.firstOrNull()

            if (newJobId == null) {
                response.respond {
                    this.content = "FAILED: Could not retry failed games: ${error ?: "Unknown error"}"
                }
                Logger.error("Failed to retry games: $error")
                return
            }

            Logger.info("Retry job $newJobId created from original job $jobId")

            response.respond {
                this.content = "Retry job started: `$newJobId`\nPolling for progress..."
            }

            val originalJobId = jobId

            val pollingResult =
                GameWeekPollingUtils.pollGameWeekJob(
                    gameClient = gameClient,
                    response = response,
                    config =
                        PollingConfig(
                            jobId = newJobId,
                            title = "Retry Job -- `$newJobId`\n(Original job: `$originalJobId`)",
                            onComplete = { pollingResult ->
                                buildString {
                                    val interrupted = GameWeekPollingUtils.interruptedJobMessage(pollingResult)
                                    if (interrupted != null) {
                                        appendLine(interrupted)
                                        appendLine("Job ID: `$newJobId`")
                                    } else if (pollingResult.failedGames > 0) {
                                        appendLine(
                                            "Retry completed with ${pollingResult.failedGames} failure(s). " +
                                                "Use `/retry_week` again with job ID `$newJobId` to retry remaining failures.",
                                        )
                                    } else {
                                        appendLine("All ${pollingResult.startedGames} retried games started successfully!")
                                    }
                                }
                            },
                            onTimeout = { retryJobId ->
                                val timeoutMinutes = GameWeekPollingUtils.getTimeoutMinutes()
                                "**Polling Timeout**\n\n" +
                                    "Polling stopped after $timeoutMinutes minutes. " +
                                    "The retry job may still be running in the background.\n\n" +
                                    "Retry Job ID: `$retryJobId`\n" +
                                    "Original Job ID: `$originalJobId`\n" +
                                    "Check the website or use `/retry_week` with the retry job ID to check status."
                            },
                        ),
                )

            if (pollingResult.jobCompleted) {
                Logger.info(
                    "Retry job $newJobId finished: ${pollingResult.finalStatus} " +
                        "(started=${pollingResult.startedGames}, failed=${pollingResult.failedGames})",
                )
            }
        } catch (e: Exception) {
            Logger.error("Error in retry week command: ${e.message}")
            response.respond {
                this.content = "FAILED: Error retrying games: ${e.message}"
            }
        }
    }
}
