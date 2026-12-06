package com.fcfb.discord.refbot.config.jackson.deserializers

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.JsonDeserializer
import com.fcfb.discord.refbot.model.enums.game.WeatherCondition

class WeatherConditionDeserializer : JsonDeserializer<WeatherCondition?>() {
    override fun deserialize(
        parser: JsonParser,
        ctxt: DeserializationContext,
    ): WeatherCondition? {
        val value = parser.text.uppercase()
        return WeatherCondition.entries.find { it.name == value }
            ?: throw IllegalArgumentException("Invalid Weather Condition value: $value")
    }
}
