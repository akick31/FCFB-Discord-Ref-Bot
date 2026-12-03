package com.fcfb.discord.refbot.exception

class InvalidOffensiveNumberSubmissionException(gameId: Int? = null) :
    Exception("Invalid offensive number submission${gameId?.let { " for game $it" } ?: ""}")
