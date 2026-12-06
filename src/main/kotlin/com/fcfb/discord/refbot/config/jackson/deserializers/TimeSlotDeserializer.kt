package com.fcfb.discord.refbot.config.jackson.deserializers

import com.fasterxml.jackson.core.JsonParser
import com.fasterxml.jackson.databind.DeserializationContext
import com.fasterxml.jackson.databind.JsonDeserializer
import com.fcfb.discord.refbot.model.enums.game.TimeSlot

class TimeSlotDeserializer : JsonDeserializer<TimeSlot?>() {
    override fun deserialize(
        parser: JsonParser,
        ctxt: DeserializationContext,
    ): TimeSlot? {
        val value = parser.text.uppercase()
        return TimeSlot.entries.find { it.name == value }
            ?: throw IllegalArgumentException("Invalid Time Slot value: $value")
    }
}
