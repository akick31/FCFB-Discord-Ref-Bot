package com.fcfb.discord.refbot.exception

class NumberConfirmationMessageFailedException(gameId: Int? = null) :
    Exception("Failed to send number confirmation message${gameId?.let { " for game $it" } ?: ""}")
