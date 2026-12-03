package com.fcfb.discord.refbot.api.utils

import java.util.Properties

object ApiUrlConfig {
    fun loadBaseUrl(): String {
        val stream =
            this::class.java.classLoader.getResourceAsStream("application.properties")
                ?: throw RuntimeException("application.properties file not found")
        val properties = Properties()
        properties.load(stream)
        return properties.getProperty("api.url")
            ?: throw RuntimeException("api.url not set in application.properties")
    }
}
