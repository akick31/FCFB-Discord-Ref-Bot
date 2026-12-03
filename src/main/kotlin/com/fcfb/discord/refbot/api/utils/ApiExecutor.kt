package com.fcfb.discord.refbot.api.utils

import com.fcfb.discord.refbot.utils.system.Logger
import io.ktor.client.HttpClient
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText

class ApiExecutor(private val apiUtils: ApiUtils) {
    companion object {
        const val CONNECTION_REFUSED_MESSAGE = "Connection refused. Arceus API is likely not running."
    }

    suspend fun <T> execute(
        httpClient: HttpClient,
        fallbackLog: String,
        parse: (String) -> T,
        perform: suspend (HttpClient) -> HttpResponse,
    ): Map<T?, String?> {
        return try {
            val response = perform(httpClient)
            val jsonResponse = response.bodyAsText()
            apiUtils.errorFrom(response, jsonResponse)?.let { return mapOf(null to it) }
            mapOf(parse(jsonResponse) to null)
        } catch (e: Exception) {
            Logger.error(e.message ?: fallbackLog)
            if (e.message?.contains("Connection refused") == true) {
                Logger.error("Connection refused. Is the API running?")
                mapOf(null to CONNECTION_REFUSED_MESSAGE)
            } else {
                mapOf(null to e.message)
            }
        }
    }
}
