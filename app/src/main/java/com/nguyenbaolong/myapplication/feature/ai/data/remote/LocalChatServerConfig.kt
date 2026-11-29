package com.nguyenbaolong.myapplication.feature.ai.data.remote

/**
 * Internal backend configuration compiled into the app for release builds.
 * Replace [BASE_URL] and [APP_KEY] with your deployed HTTPS/Tunnel endpoint and server APP_KEY
 * before building the final release APK.
 */
object LocalChatServerConfig {
    const val BASE_URL: String = "http://10.0.2.2:8000"
    const val APP_KEY: String = "anhemclaude"
    val PERSONA: String? = null
}
