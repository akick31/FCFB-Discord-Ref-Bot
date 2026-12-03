package com.fcfb.discord.refbot.koin

import com.fcfb.discord.refbot.FCFBDiscordRefBot
import com.fcfb.discord.refbot.api.game.ChartClient
import com.fcfb.discord.refbot.api.game.GameClient
import com.fcfb.discord.refbot.api.game.GameWriteupClient
import com.fcfb.discord.refbot.api.game.PlayAnimationClient
import com.fcfb.discord.refbot.api.game.PlayClient
import com.fcfb.discord.refbot.api.game.ScorebugClient
import com.fcfb.discord.refbot.api.team.ConferenceClient
import com.fcfb.discord.refbot.api.team.TeamClient
import com.fcfb.discord.refbot.api.user.FCFBUserClient
import com.fcfb.discord.refbot.api.utils.ApiExecutor
import com.fcfb.discord.refbot.api.utils.ApiUtils
import com.fcfb.discord.refbot.commands.coach.FireCoachCommand
import com.fcfb.discord.refbot.commands.coach.GetTeamCoachesCommand
import com.fcfb.discord.refbot.commands.coach.HireCoachCommand
import com.fcfb.discord.refbot.commands.coach.HireInterimCoachCommand
import com.fcfb.discord.refbot.commands.coach.SubCoachCommand
import com.fcfb.discord.refbot.commands.game.DeleteGameCommand
import com.fcfb.discord.refbot.commands.game.EndAllGamesCommand
import com.fcfb.discord.refbot.commands.game.EndGameCommand
import com.fcfb.discord.refbot.commands.game.GameInfoCommand
import com.fcfb.discord.refbot.commands.game.HighlightCommand
import com.fcfb.discord.refbot.commands.game.MessageAllGamesCommand
import com.fcfb.discord.refbot.commands.game.PreviousPlayCommand
import com.fcfb.discord.refbot.commands.game.ReopenGameCommand
import com.fcfb.discord.refbot.commands.game.RestartGameCommand
import com.fcfb.discord.refbot.commands.game.RetryWeekCommand
import com.fcfb.discord.refbot.commands.game.RollbackCommand
import com.fcfb.discord.refbot.commands.game.ScoreChartCommand
import com.fcfb.discord.refbot.commands.game.StartGameCommand
import com.fcfb.discord.refbot.commands.game.StartScrimmageCommand
import com.fcfb.discord.refbot.commands.game.StartWeekCommand
import com.fcfb.discord.refbot.commands.game.WinProbabilityCommand
import com.fcfb.discord.refbot.commands.infrastructure.Command
import com.fcfb.discord.refbot.commands.infrastructure.CommandRegistry
import com.fcfb.discord.refbot.commands.system.DogReportCommand
import com.fcfb.discord.refbot.commands.system.HelpCommand
import com.fcfb.discord.refbot.commands.user.ApiKeyCommand
import com.fcfb.discord.refbot.commands.user.GetRoleCommand
import com.fcfb.discord.refbot.commands.user.PingCommand
import com.fcfb.discord.refbot.config.server.KtorServerConfig
import com.fcfb.discord.refbot.handlers.api.DelayOfGameHandler
import com.fcfb.discord.refbot.handlers.api.GameFinalizationRollbackHandler
import com.fcfb.discord.refbot.handlers.api.GameModeHandler
import com.fcfb.discord.refbot.handlers.api.StartGameHandler
import com.fcfb.discord.refbot.handlers.discord.CloseGameAlertHandler
import com.fcfb.discord.refbot.handlers.discord.CoinTossMessageHandler
import com.fcfb.discord.refbot.handlers.discord.CommissionerNotificationHandler
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageHandler
import com.fcfb.discord.refbot.handlers.discord.DiscordMessageSender
import com.fcfb.discord.refbot.handlers.discord.GameMessageContentBuilder
import com.fcfb.discord.refbot.handlers.discord.GameScorePoster
import com.fcfb.discord.refbot.handlers.discord.PlayAnimationHandler
import com.fcfb.discord.refbot.handlers.discord.RedZoneChannelHandler
import com.fcfb.discord.refbot.handlers.discord.TextChannelThreadHandler
import com.fcfb.discord.refbot.handlers.discord.UpsetAlertHandler
import com.fcfb.discord.refbot.handlers.game.GameHandler
import com.fcfb.discord.refbot.handlers.system.ErrorHandler
import com.fcfb.discord.refbot.handlers.system.FileHandler
import com.fcfb.discord.refbot.utils.game.GameDescriptionUtils
import com.fcfb.discord.refbot.utils.game.GameParsingUtils
import com.fcfb.discord.refbot.utils.game.GameStateUtils
import com.fcfb.discord.refbot.utils.game.GameUtils
import com.fcfb.discord.refbot.utils.health.HealthChecks
import com.fcfb.discord.refbot.utils.system.DiscordReadinessState
import com.fcfb.discord.refbot.utils.system.Properties
import com.fcfb.discord.refbot.utils.system.SystemUtils
import dev.kord.common.annotation.KordPreview
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

@OptIn(KordPreview::class)
val appModule =
    module {
        singleOf(::ApiUtils)
        singleOf(::ApiExecutor)
        singleOf(::ScorebugClient)
        singleOf(::PlayAnimationClient)
        singleOf(::FileHandler)
        singleOf(::HelpCommand) bind Command::class
        singleOf(::HealthChecks)
        singleOf(::Properties)
        singleOf(::SystemUtils)
        singleOf(::DiscordReadinessState)
        single { get<Properties>().getDiscordProperties() }

        singleOf(::ChartClient)
        singleOf(::GameClient)
        singleOf(::GameWriteupClient)
        singleOf(::PlayClient)
        singleOf(::TeamClient)
        singleOf(::ConferenceClient)
        singleOf(::FCFBUserClient)
        singleOf(::ErrorHandler)
        singleOf(::TextChannelThreadHandler)
        singleOf(::GameParsingUtils)
        singleOf(::GameStateUtils)
        singleOf(::GameDescriptionUtils)
        singleOf(::GameUtils)
        singleOf(::StartGameHandler)
        singleOf(::KtorServerConfig)
        singleOf(::GameHandler)
        singleOf(::DelayOfGameHandler)
        singleOf(::GameModeHandler)
        singleOf(::GameFinalizationRollbackHandler)
        singleOf(::RedZoneChannelHandler)
        singleOf(::PlayAnimationHandler)
        singleOf(::CloseGameAlertHandler)
        singleOf(::UpsetAlertHandler)
        singleOf(::DeleteGameCommand) bind Command::class
        singleOf(::RestartGameCommand) bind Command::class
        singleOf(::EndGameCommand) bind Command::class
        singleOf(::EndAllGamesCommand) bind Command::class
        singleOf(::FireCoachCommand) bind Command::class
        singleOf(::GameInfoCommand) bind Command::class
        singleOf(::HireCoachCommand) bind Command::class
        singleOf(::HireInterimCoachCommand) bind Command::class
        singleOf(::MessageAllGamesCommand) bind Command::class
        singleOf(::PingCommand) bind Command::class
        singleOf(::DogReportCommand) bind Command::class
        singleOf(::StartGameCommand) bind Command::class
        singleOf(::StartScrimmageCommand) bind Command::class
        singleOf(::StartWeekCommand) bind Command::class
        singleOf(::RetryWeekCommand) bind Command::class
        singleOf(::SubCoachCommand) bind Command::class
        singleOf(::GetRoleCommand) bind Command::class
        singleOf(::GetTeamCoachesCommand) bind Command::class
        singleOf(::RollbackCommand) bind Command::class
        singleOf(::ReopenGameCommand) bind Command::class
        singleOf(::ScoreChartCommand) bind Command::class
        singleOf(::WinProbabilityCommand) bind Command::class
        singleOf(::PreviousPlayCommand) bind Command::class
        singleOf(::HighlightCommand) bind Command::class
        singleOf(::ApiKeyCommand) bind Command::class
        singleOf(::CommandRegistry)
        singleOf(::FCFBDiscordRefBot)
        singleOf(::DiscordMessageSender)
        singleOf(::GameMessageContentBuilder)
        singleOf(::GameScorePoster)
        singleOf(::DiscordMessageHandler)
        singleOf(::CommissionerNotificationHandler)
        singleOf(::CoinTossMessageHandler)
    }
