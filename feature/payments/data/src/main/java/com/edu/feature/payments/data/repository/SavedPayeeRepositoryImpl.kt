package com.edu.feature.payments.data.repository

import com.edu.core.database.dao.SavedPayeeDao
import com.edu.core.database.entity.SavedPayeeEntity
import com.edu.feature.payments.domain.model.Payee
import com.edu.feature.payments.domain.repository.SavedPayeeRepository
import kotlinx.coroutines.flow.first
import java.time.Clock

/** Saved payees in Room (`saved_payees`). Bank details only; never logged. */
class SavedPayeeRepositoryImpl(
    private val dao: SavedPayeeDao,
    private val clock: Clock,
) : SavedPayeeRepository {

    override suspend fun getSavedPayees(): List<Payee> =
        dao.observeSavedPayees().first().map { entity ->
            Payee(
                name = entity.accountHolderName,
                sortCode = entity.sortCode,
                accountNumber = entity.accountNumber,
                isSaved = true,
            )
        }

    override suspend fun savePayee(payee: Payee) {
        val sortCode = payee.sortCode?.filter { it.isDigit() } ?: return
        val accountNumber = payee.accountNumber ?: return
        if (dao.findByBankDetails(sortCode, accountNumber) != null) return
        dao.insert(
            SavedPayeeEntity(
                accountHolderName = payee.name.trim(),
                sortCode = sortCode,
                accountNumber = accountNumber,
                nickname = null,
                createdAtEpochMillis = clock.millis(),
            ),
        )
    }
}
