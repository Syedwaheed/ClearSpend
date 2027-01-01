package com.edu.core.network.backend

/**
 * Settings for the ClearSpend backend (android-integration.md), built in :app from
 * BuildConfig ← local.properties. The app never holds TrueLayer secrets; [apiKey] is only
 * a basic gate (a key inside an APK can be extracted), so it must never be logged or committed.
 */
data class BackendConfig(
    val baseUrl: String,
    val apiKey: String,
) {
    /** True when a real request can be authenticated. */
    val hasApiKey: Boolean get() = apiKey.isNotBlank()

    override fun toString(): String = "BackendConfig(baseUrl=$baseUrl, apiKey=***)"
}
