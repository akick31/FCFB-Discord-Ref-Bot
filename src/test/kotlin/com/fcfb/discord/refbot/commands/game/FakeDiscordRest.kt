package com.fcfb.discord.refbot.commands.game

import dev.kord.common.entity.DiscordMessage
import dev.kord.common.entity.MessageFlag
import dev.kord.common.entity.Snowflake
import dev.kord.common.entity.optional.Optional
import dev.kord.core.Kord
import dev.kord.core.behavior.channel.MessageChannelBehavior
import dev.kord.core.behavior.interaction.response.DeferredPublicMessageInteractionResponseBehavior
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.rest.json.request.MultipartInteractionResponseCreateRequest
import dev.kord.rest.json.request.MultipartInteractionResponseModifyRequest
import dev.kord.rest.json.request.MultipartMessageCreateRequest
import dev.kord.rest.service.ChannelService
import dev.kord.rest.service.InteractionService
import dev.kord.rest.service.RestClient
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

/**
 * Wires a Kord whose REST layer records the requests the real Kord facades produce instead of
 * reaching Discord. Commands run their genuine `respond`/`respondPublic`/`createMessage` code, which
 * applies the builder lambda and then calls these service methods, so tests can assert the resulting
 * message content and attachments.
 */
class FakeDiscordRest {
    val kord = mockk<Kord>()
    private val restClient = mockk<RestClient>()
    val interactionService = mockk<InteractionService>()
    val channelService = mockk<ChannelService>()

    val createResponseRequests = mutableListOf<MultipartInteractionResponseCreateRequest>()
    val modifyResponseRequests = mutableListOf<MultipartInteractionResponseModifyRequest>()
    val createMessageRequests = mutableListOf<MultipartMessageCreateRequest>()

    init {
        every { kord.rest } returns restClient
        every { kord.defaultSupplier } returns mockk()
        every { restClient.interaction } returns interactionService
        every { restClient.channel } returns channelService

        coEvery {
            interactionService.createInteractionResponse(any(), any(), any<MultipartInteractionResponseCreateRequest>())
        } answers {
            createResponseRequests += thirdArg<MultipartInteractionResponseCreateRequest>()
        }

        coEvery {
            interactionService.modifyInteractionResponse(any(), any(), any<MultipartInteractionResponseModifyRequest>())
        } answers {
            modifyResponseRequests += thirdArg<MultipartInteractionResponseModifyRequest>()
            mockk<DiscordMessage>(relaxed = true)
        }

        coEvery { channelService.createMessage(any(), any<MultipartMessageCreateRequest>()) } answers {
            createMessageRequests += secondArg<MultipartMessageCreateRequest>()
            mockk<DiscordMessage>(relaxed = true)
        }
    }

    fun bindInteraction(interaction: ChatInputCommandInteraction) {
        every { interaction.kord } returns kord
        every { interaction.id } returns Snowflake(1)
        every { interaction.applicationId } returns Snowflake(1)
        every { interaction.token } returns "token"
    }

    fun bindChannel(channel: MessageChannelBehavior) {
        every { channel.kord } returns kord
    }

    fun bindResponse(response: DeferredPublicMessageInteractionResponseBehavior) {
        every { response.kord } returns kord
        every { response.applicationId } returns Snowflake(1)
        every { response.token } returns "token"
    }
}

internal fun <T> Optional<T>.valueOrNull(): T? = (this as? Optional.Value<T>)?.value

internal fun MultipartInteractionResponseCreateRequest.isEphemeral() =
    MessageFlag.Ephemeral in (request.data.valueOrNull()?.flags?.valueOrNull()?.values ?: emptySet())
