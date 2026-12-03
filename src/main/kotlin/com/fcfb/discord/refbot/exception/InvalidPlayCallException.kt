package com.fcfb.discord.refbot.exception

class InvalidPlayCallException(messageContent: String) : Exception("Invalid play call: $messageContent")
