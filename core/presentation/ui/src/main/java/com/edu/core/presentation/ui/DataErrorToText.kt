package com.edu.core.presentation.ui

import com.edu.core.domain.util.DataError

fun DataError.asUiText(): UiText{
    return when(this){

        DataError.NetworkError.REQUEST_TIMEOUT -> UiText.StringResource(
            R.string.error_request_timeout
        )
        DataError.NetworkError.TOO_MANY_REQUESTS -> UiText.StringResource(
            R.string.error_too_many_requests
        )
        DataError.NetworkError.NO_INTERNET -> UiText.StringResource(
            R.string.error_no_internet
        )
        DataError.NetworkError.PAYLOAD_TOO_LARGE -> UiText.StringResource(
            R.string.error_payload_too_large
        )
        DataError.NetworkError.SERVER_ERROR -> UiText.StringResource(
            R.string.error_server_error
        )
        DataError.NetworkError.SERIALIZATION -> UiText.StringResource(
            R.string.error_serialization
        )
        DataError.NetworkError.INVALID_PAYEE_NAME -> UiText.StringResource(
            R.string.error_invalid_payee_name
        )
        DataError.NetworkError.INVALID_SORT_CODE -> UiText.StringResource(
            R.string.error_invalid_sort_code
        )
        DataError.NetworkError.INVALID_ACCOUNT_NUMBER -> UiText.StringResource(
            R.string.error_invalid_account_number
        )
        DataError.NetworkError.INSUFFICIENT_FUNDS -> UiText.StringResource(
            R.string.error_insufficient_funds
        )
        DataError.UserError.INCOMPLETE_PROFILE -> UiText.StringResource(
            R.string.error_incomplete_profile
        )
        DataError.LocalError.DISKFULL -> UiText.StringResource(
            R.string.error_disk_full
        )
        else -> UiText.StringResource(
            R.string.error_unknown
        )

    }
}
