package com.fcfb.discord.refbot.model.dto

import com.fasterxml.jackson.annotation.JsonProperty

data class Pageable(
    @JsonProperty("sort") val sort: Sort,
    @JsonProperty("offset") val offset: Int,
    @JsonProperty("page_number") val pageNumber: Int,
    @JsonProperty("page_size") val pageSize: Int,
    @JsonProperty("paged") val paged: Boolean,
    @JsonProperty("unpaged") val unpaged: Boolean,
)
