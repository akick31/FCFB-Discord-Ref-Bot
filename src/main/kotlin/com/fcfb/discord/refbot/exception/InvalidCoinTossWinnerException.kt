package com.fcfb.discord.refbot.exception

class InvalidCoinTossWinnerException(gameId: Int? = null) :
    Exception("Invalid coin toss winner${gameId?.let { " for game $it" } ?: ""}")
