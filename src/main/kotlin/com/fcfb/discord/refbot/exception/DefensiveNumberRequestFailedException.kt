package com.fcfb.discord.refbot.exception

class DefensiveNumberRequestFailedException(gameId: Int? = null) :
    Exception("Failed to send defensive number request${gameId?.let { " for game $it" } ?: ""}")
