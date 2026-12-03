package com.fcfb.discord.refbot.model.dto

data class PollingResult(
    val jobCompleted: Boolean,
    val finalStatus: String?,
    val totalGames: Int,
    val startedGames: Int,
    val failedGames: Int,
    val currentIndex: Int,
)
