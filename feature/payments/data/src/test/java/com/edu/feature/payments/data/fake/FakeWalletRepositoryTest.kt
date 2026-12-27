package com.edu.feature.payments.data.fake

import com.edu.core.domain.util.Result
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FakeWalletRepositoryTest {

    @Test
    fun `Should hold the configured balance`() = runTest {
        val result = FakeWalletRepository(BigDecimal("12.50")).getWallet()

        assertEquals(BigDecimal("12.50"), (result as Result.Success).data.available)
    }
}
