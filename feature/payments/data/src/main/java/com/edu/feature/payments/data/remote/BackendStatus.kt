package com.edu.feature.payments.data.remote

import com.edu.core.domain.util.DataError

/**
 * 401 from the ClearSpend backend means it rejected our API key, NOT that the user's bank
 * consent expired, so it must not be UNAUTHORIZED (which sends the user back to Connect Bank).
 * Other statuses use the shared mapping in core:network.
 */
internal fun backendStatus(status: Int): DataError.NetworkError? =
    if (status == 401) DataError.NetworkError.UNKNOWN else null
