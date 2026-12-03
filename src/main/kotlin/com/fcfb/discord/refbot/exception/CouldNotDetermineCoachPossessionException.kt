package com.fcfb.discord.refbot.exception

class CouldNotDetermineCoachPossessionException(gameId: Int? = null) :
    Exception("Could not determine which coach has possession${gameId?.let { " for game $it" } ?: ""}")
