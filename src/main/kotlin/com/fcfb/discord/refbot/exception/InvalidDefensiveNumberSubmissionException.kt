package com.fcfb.discord.refbot.exception

class InvalidDefensiveNumberSubmissionException(gameId: Int? = null) :
    Exception("Invalid defensive number submission${gameId?.let { " for game $it" } ?: ""}")
