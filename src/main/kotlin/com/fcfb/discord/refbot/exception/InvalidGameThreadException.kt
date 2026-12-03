package com.fcfb.discord.refbot.exception

class InvalidGameThreadException(gameId: Int? = null) : Exception("Could not find game thread${gameId?.let { " for game $it" } ?: ""}")
