package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 401 from the ClearSpend backend means it rejected our API key, NOT that the user's bank
 * consent expired, so it must not be UNAUTHORIZED (which sends the user back to Connect Bank).
 * Other statuses use the shared mapping in core:network.
 */
internal fun backendStatus(status: Int): DataError.NetworkError? =
    if (status == 401) DataError.NetworkError.UNKNOWN else null

/**
 * A backend 400 names the bad payee field as `{"error":"Invalid payee name" | "Invalid sort code" |
 * "Invalid account number"}`; a payout the wallet cannot cover is a 422 `{"error":"Insufficient wallet balance"}`.
 */
internal fun backendErrorBody(status: Int, body: String): DataError.NetworkError? = when (status) {
    400 -> when (errorMessage(body)) {
        "Invalid payee name" -> DataError.NetworkError.INVALID_PAYEE_NAME
        "Invalid sort code" -> DataError.NetworkError.INVALID_SORT_CODE
        "Invalid account number" -> DataError.NetworkError.INVALID_ACCOUNT_NUMBER
        else -> null
    }
    422 -> if (errorMessage(body) == "Insufficient wallet balance") DataError.NetworkError.INSUFFICIENT_FUNDS else null
    else -> null
}

/** The body's `error` text, or null when it is not a JSON object carrying a string there. */
private fun errorMessage(body: String): String? = try {
    Json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.contentOrNull
} catch (e: IllegalArgumentException) {
    // Covers SerializationException and a JSON element of the wrong shape.
    null
}
