package com.fcfb.discord.refbot.exception

class MissingPlayResultException(gameId: Int? = null) :
    Exception("Play has no result${gameId?.let { " for game $it" } ?: ""}")
