package com.edu.feature.payments.data.mapper

import com.edu.core.domain.model.WalletTransactionDirection
import com.edu.feature.payments.data.remote.dto.WalletDto
import com.edu.feature.payments.data.remote.dto.WalletTransactionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant

class WalletMapperTest {

    private val mapper = WalletMapper()

    private fun tx(
        direction: String = "credit",
        minor: Long = 1000,
        createdAt: String? = null,
        settledAt: String? = null,
    ) = WalletTransactionDto("t1", "external_payment", direction, "GBP", minor, "settled", createdAt, settledAt)

    @Test
    fun `Should convert balances from minor units to pounds`() =
        assertEquals(BigDecimal("1029.00"), mapper.toDomain(WalletDto("w", "GBP", 102900, 103100)).available)

    @Test
    fun `Should keep the current balance separate from the available one`() =
        assertEquals(BigDecimal("1031.00"), mapper.toDomain(WalletDto("w", "GBP", 102900, 103100)).current)

    @Test
    fun `Should map a debit entry to DEBIT`() =
        assertEquals(WalletTransactionDirection.DEBIT, mapper.toDomain(tx(direction = "debit")).direction)

    @Test
    fun `Should map an unknown direction to CREDIT`() =
        assertEquals(WalletTransactionDirection.CREDIT, mapper.toDomain(tx(direction = "sideways")).direction)

    @Test
    fun `Should convert an entry amount to pounds`() =
        assertEquals(BigDecimal("1.00"), mapper.toDomain(tx(minor = 100)).amount)

    @Test
    fun `Should use created_at when present`() = assertEquals(
        Instant.parse("2026-12-26T22:24:23Z"),
        mapper.toDomain(tx(createdAt = "2026-12-26T22:24:23Z", settledAt = "2026-12-27T00:00:00Z")).occurredAt,
    )

    @Test
    fun `Should fall back to settled_at when created_at is null`() = assertEquals(
        Instant.parse("2026-12-26T20:46:17.933003Z"),
        mapper.toDomain(tx(settledAt = "2026-12-26T20:46:17.933003Z")).occurredAt,
    )

    @Test
    fun `Should give no date when both dates are missing`() = assertNull(mapper.toDomain(tx()).occurredAt)

    @Test
    fun `Should give no date when the date cannot be parsed`() = assertNull(mapper.toDomain(tx(createdAt = "yesterday")).occurredAt)
}
