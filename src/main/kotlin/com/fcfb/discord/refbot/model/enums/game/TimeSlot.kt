package com.fcfb.discord.refbot.model.enums.game

enum class TimeSlot(val description: String, val kickoffTimeEt: String) {
    NOON("Noon", "12:00 PM ET"),
    AFTERNOON("Afternoon", "3:30 PM ET"),
    PRIMETIME("Primetime", "7:30 PM ET"),
    LATE_NIGHT("Late Night", "10:30 PM ET"),
}
