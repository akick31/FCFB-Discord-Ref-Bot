package com.fcfb.discord.refbot.exception

class CouldNotDetermineTeamPossessionException(gameId: Int? = null) :
    Exception("Could not determine which team has possession${gameId?.let { " for game $it" } ?: ""}")
