package com.fcfb.discord.refbot.exception

class OffensiveNumberRequestFailedException(gameId: Int? = null) :
    Exception("Failed to send offensive number request${gameId?.let { " for game $it" } ?: ""}")
