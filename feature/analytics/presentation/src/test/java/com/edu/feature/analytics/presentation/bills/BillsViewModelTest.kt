package com.edu.feature.analytics.presentation.bills

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.model.RecurringPayments
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import com.edu.feature.analytics.presentation.fake.FakeBillsContentUiMapper
import com.edu.feature.analytics.presentation.fake.billsOverviewUseCase
import com.edu.feature.analytics.presentation.model.BillsContentUi
import com.edu.feature.analytics.presentation.model.BillsTabContentUi
import com.edu.feature.analytics.presentation.model.BillsTabUi
import com.edu.feature.analytics.presentation.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class BillsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: AnalyticsRepository = mockk()

    private val loaded = BillsUiState(
        content = BillsContentUi(BillsTabContentUi("dd", null, emptyList()), null, false, null),
    )

    @Before
    fun setUp() {
        coEvery { repository.getRecurringPayments() } returns Result.Success(RecurringPayments(emptyList(), emptyList()))
    }

    private fun createViewModel(
        initialState: BillsUiState = BillsUiState(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = BillsViewModel(
        savedStateHandle = savedStateHandle,
        initialState = initialState,
        analyticsRepository = repository,
        getBillsOverview = billsOverviewUseCase(),
        contentMapper = FakeBillsContentUiMapper(),
    )

    private fun restored(state: BillsUiState) = SavedStateHandle(mapOf("ui_state" to state))

    @Test
    fun `Should show the direct debit tab content When the load succeeds`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("dd-0", viewModel.uiState.value.tabContent?.formattedMonthlyTotal)
    }

    @Test
    fun `Should switch to standing orders When that tab is selected`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(BillsAction.TabSelected(BillsTabUi.STANDING_ORDERS))
        advanceUntilIdle()

        assertEquals("so-0", viewModel.uiState.value.tabContent?.formattedMonthlyTotal)
    }

    @Test
    fun `Should have no tab content When that list failed`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(loaded))
        viewModel.onAction(BillsAction.TabSelected(BillsTabUi.STANDING_ORDERS))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.tabContent)
    }

    @Test
    fun `Should show the error state When the load fails`() = runTest {
        coEvery { repository.getRecurringPayments() } returns Result.Error(DataError.NetworkError.SERVER_ERROR)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasError)
    }

    @Test
    fun `Should recover When retry succeeds`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(BillsUiState(hasError = true)))
        viewModel.onAction(BillsAction.RetryClicked)
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.hasError)
    }

    @Test
    fun `Should route to Connect Bank When consent has expired`() = runTest {
        coEvery { repository.getRecurringPayments() } returns Result.Error(DataError.NetworkError.UNAUTHORIZED)
        val viewModel = createViewModel()

        viewModel.effect.test {
            assertEquals(BillsEffect.NavigateToConnectBank, awaitItem())
        }
    }

    @Test
    fun `Should not load again When state with content is restored`() = runTest {
        createViewModel(savedStateHandle = restored(loaded))
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.getRecurringPayments() }
    }
}
