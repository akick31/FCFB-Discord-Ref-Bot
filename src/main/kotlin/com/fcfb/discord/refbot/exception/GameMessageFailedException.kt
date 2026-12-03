package com.fcfb.discord.refbot.exception

class GameMessageFailedException(gameId: Int? = null) :
    Exception("Failed to send game message${gameId?.let { " for game $it" } ?: ""}")
