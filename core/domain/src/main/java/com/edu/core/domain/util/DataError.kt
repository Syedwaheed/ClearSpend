package com.edu.core.domain.util

sealed interface DataError: Error{
    enum class NetworkError: DataError {
        REQUEST_TIMEOUT,
        UNAUTHORIZED,
        CONFLICT,
        TOO_MANY_REQUESTS,
        NO_INTERNET,
        PAYLOAD_TOO_LARGE,
        SERVER_ERROR,
        SERIALIZATION,
        UNKNOWN,
        NOT_FOUND,

        /** Payments backend 400 "Invalid payee name". */
        INVALID_PAYEE_NAME,

        /** Payments backend 400 "Invalid sort code". */
        INVALID_SORT_CODE,

        /** Payments backend 400 "Invalid account number". */
        INVALID_ACCOUNT_NUMBER,

        /** Payouts backend 422 "Insufficient wallet balance". */
        INSUFFICIENT_FUNDS,
    }

    /** The user's own profile is not good enough to continue (nothing was sent anywhere). */
    enum class UserError: DataError {
        /** A payment needs the user's name and an email address. */
        INCOMPLETE_PROFILE
    }
    enum class LocalError: DataError {
        DISKFULL
    }
}
