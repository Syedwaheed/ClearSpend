package com.edu.feature.payments.domain.repository

import com.edu.feature.payments.domain.model.Payee

/** Payees the user chose to keep ("Save as a payee for next time"), stored locally in Room. */
interface SavedPayeeRepository {

    /** Newest first. */
    suspend fun getSavedPayees(): List<Payee>

    /** Saves [payee]; saving the same sort code and account number again is a no-op. */
    suspend fun savePayee(payee: Payee)
}
