package com.edu.feature.payments.data.mapper

import com.edu.feature.payments.data.remote.dto.CreatePaymentResponseDto
import com.edu.feature.payments.data.remote.dto.PaymentDto
import com.edu.feature.payments.domain.model.PaymentCreated
import com.edu.feature.payments.domain.model.PaymentRequest
import com.edu.feature.payments.domain.model.PaymentStatus
import com.edu.feature.payments.domain.model.PaymentStatusUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class PaymentMapperTest {

    private val mapper = PaymentMapper()

    private fun request(amount: String = "20.00") = PaymentRequest(
        amount = BigDecimal(amount),
        beneficiaryName = "Mr John Smith",
        sortCode = "040668",
        accountNumber = "00000000",
        reference = "Rent June",
        userName = "Waheed Shah",
        userEmail = "w@example.com",
    )

    @Test
    fun `Should convert pounds to minor units`() = assertEquals(2000L, mapper.toDto(request("20.00")).amountInMinor)

    @Test
    fun `Should convert pence exactly`() = assertEquals(4401L, mapper.toDto(request("44.01")).amountInMinor)

    @Test
    fun `Should convert a whole number of pounds`() = assertEquals(8000L, mapper.toDto(request("80")).amountInMinor)

    @Test
    fun `Should not lose pence on 0 point 1 plus 0 point 2 style values`() =
        assertEquals(30L, mapper.toDto(request("0.30")).amountInMinor)

    @Test
    fun `Should carry the beneficiary details`() {
        val beneficiary = mapper.toDto(request()).beneficiary

        assertEquals(
            Triple("Mr John Smith", "040668", "00000000"),
            Triple(beneficiary?.accountHolderName, beneficiary?.sortCode, beneficiary?.accountNumber),
        )
    }

    @Test
    fun `Should carry the reference at the top level`() = assertEquals("Rent June", mapper.toDto(request()).reference)

    @Test
    fun `Should carry the paying user`() {
        val user = mapper.toDto(request()).user

        assertEquals("Waheed Shah" to "w@example.com", user.name to user.email)
    }

    @Test
    fun `Should send GBP`() = assertEquals("GBP", mapper.toDto(request()).currency)

    @Test
    fun `Should map a created payment`() {
        val dto = CreatePaymentResponseDto("pay_1", "tok", status = "authorization_required")

        assertEquals(PaymentCreated("pay_1", "tok", PaymentStatus.AUTHORIZATION_REQUIRED, true), mapper.toDomain(dto, true))
    }

    @Test
    fun `Should map every v3 status`() {
        val statuses = listOf("authorization_required", "authorizing", "authorized", "executed", "settled", "failed").map(mapper::toStatus)

        assertEquals(
            listOf(
                PaymentStatus.AUTHORIZATION_REQUIRED,
                PaymentStatus.AUTHORIZING,
                PaymentStatus.AUTHORIZED,
                PaymentStatus.EXECUTED,
                PaymentStatus.SETTLED,
                PaymentStatus.FAILED,
            ),
            statuses,
        )
    }

    @Test
    fun `Should treat an unknown status as in progress`() = assertEquals(PaymentStatus.AUTHORIZING, mapper.toStatus("attempt_something"))

    @Test
    fun `Should map a failed payment with its stage and reason`() {
        val dto = PaymentDto("pay_1", "failed", failureStage = "authorizing", failureReason = "canceled")

        assertEquals(PaymentStatusUpdate("pay_1", PaymentStatus.FAILED, "authorizing", "canceled"), mapper.toDomain(dto))
    }

    @Test
    fun `Should leave the failure fields empty When the payment has not failed`() {
        assertNull(mapper.toDomain(PaymentDto("pay_1", "executed")).failureReason)
    }

    @Test
    fun `Should treat executed as a final success`() {
        assertEquals(true to true, PaymentStatus.EXECUTED.let { it.isTerminal to it.isSuccess })
    }
}
