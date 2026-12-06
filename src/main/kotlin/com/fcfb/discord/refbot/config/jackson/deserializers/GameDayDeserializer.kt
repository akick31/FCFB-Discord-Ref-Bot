package com.fcfb.discord.refbot.config.jackson.deserializers

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.JsonDeserializer
import com.fcfb.discord.refbot.model.enums.game.GameDay

class GameDayDeserializer : JsonDeserializer<GameDay?>() {
    override fun deserialize(
        parser: JsonParser,
        ctxt: DeserializationContext,
    ): GameDay? {
        val value = parser.text.uppercase()
        return GameDay.entries.find { it.name == value }
            ?: throw IllegalArgumentException("Invalid Game Day value: $value")
    }
}
