package com.fcfb.discord.refbot.model.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class Sort(
    @JsonProperty("empty") val empty: Boolean,
    @JsonProperty("sorted") val sorted: Boolean,
    @JsonProperty("unsorted") val unsorted: Boolean,
)
