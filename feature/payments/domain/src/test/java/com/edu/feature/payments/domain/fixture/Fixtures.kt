package com.edu.feature.payments.domain.fixture

import com.edu.core.domain.model.Account
import com.edu.core.domain.model.AccountNumber
import com.edu.core.domain.model.AccountType
import com.edu.core.domain.model.AccountWithBalance
import com.edu.core.domain.model.Balance
import com.edu.core.domain.model.Provider
import com.edu.core.domain.model.Transaction
import com.edu.core.domain.model.TransactionCategory
import com.edu.core.domain.model.TransactionType
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

val NOW: Instant = Instant.parse("2026-09-16T12:00:00Z")
val CLOCK: Clock = Clock.fixed(NOW, ZoneOffset.UTC)

fun account(id: String, type: AccountType = AccountType.TRANSACTION) = Account(
    accountId = id,
    accountType = type,
    displayName = "Account $id",
    provider = Provider("mock", "Mock Bank"),
    accountNumber = AccountNumber(sortCode = "040668", number = "00000000"),
)

fun balance(id: String, available: String = "44.01", overdraft: String = "100.00") = Balance(
    accountId = id,
    available = BigDecimal(available),
    current = BigDecimal("2.00"),
    overdraft = BigDecimal(overdraft),
    updateTimestamp = NOW,
)

fun accountWithBalance(id: String, type: AccountType = AccountType.TRANSACTION, withBalance: Boolean = true) =
    AccountWithBalance(account(id, type), if (withBalance) balance(id) else null)

fun transfer(
    name: String?,
    timestamp: String,
    amount: String = "-25.00",
    description: String = "FASTER PAYMENT",
    category: TransactionCategory = TransactionCategory.TRANSFER,
    pending: Boolean = false,
) = Transaction(
    transactionId = "tx-$name-$timestamp",
    accountId = "acc-1",
    timestamp = Instant.parse(timestamp),
    description = description,
    merchantName = name,
    amount = BigDecimal(amount),
    transactionType = if (amount.startsWith("-")) TransactionType.DEBIT else TransactionType.CREDIT,
    transactionCategory = category,
    isPending = pending,
)
