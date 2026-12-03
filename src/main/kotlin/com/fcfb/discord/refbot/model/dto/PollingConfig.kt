package com.fcfb.discord.refbot.model.dto

data class PollingConfig(
    val jobId: String,
    val title: String,
    val onComplete: (PollingResult) -> String,
    val onTimeout: (String) -> String,
)
