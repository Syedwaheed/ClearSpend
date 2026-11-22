package com.edu.feature.payments.data

/**
 * Settings for the ClearSpend payments backend (android-integration.md), built in
 * :app from BuildConfig ← local.properties. The app never holds TrueLayer secrets;
 * [apiKey] is only a basic gate (a key inside an APK can be extracted), so it must
 * never be logged or committed.
 */
data class PaymentsConfig(
    val baseUrl: String,
    val apiKey: String,
) {
    /** True when a real request can be authenticated. */
    val hasApiKey: Boolean get() = apiKey.isNotBlank()

    override fun toString(): String = "PaymentsConfig(baseUrl=$baseUrl, apiKey=***)"
}
