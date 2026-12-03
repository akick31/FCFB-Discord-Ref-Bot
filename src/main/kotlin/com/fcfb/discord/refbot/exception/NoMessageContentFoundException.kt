package com.fcfb.discord.refbot.exception

class NoMessageContentFoundException(scenario: String) : Exception("No message content found for $scenario")
