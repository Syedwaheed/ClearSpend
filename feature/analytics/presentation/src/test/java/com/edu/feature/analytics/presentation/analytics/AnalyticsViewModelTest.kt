package com.edu.feature.analytics.presentation.analytics

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.edu.core.domain.util.DataError
import com.edu.core.domain.util.Result
import com.edu.feature.analytics.domain.repository.AnalyticsRepository
import com.edu.feature.analytics.presentation.fake.FakeAnalyticsContentUiMapper
import com.edu.feature.analytics.presentation.fake.analyticsData
import com.edu.feature.analytics.presentation.fake.contentUi
import com.edu.feature.analytics.presentation.fake.reportUseCase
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

class AnalyticsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository: AnalyticsRepository = mockk()

    private val november = AnalyticsUiState(selectedMonthKey = "2026-11", content = contentUi("2026-11"))
    private val focused = november.copy(focusedCategory = "Food")

    @Before
    fun setUp() {
        coEvery { repository.getAnalyticsData(any()) } returns Result.Success(analyticsData())
    }

    private fun createViewModel(
        initialState: AnalyticsUiState = AnalyticsUiState(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = AnalyticsViewModel(
        savedStateHandle = savedStateHandle,
        initialState = initialState,
        analyticsRepository = repository,
        getAnalyticsReport = reportUseCase(),
        contentMapper = FakeAnalyticsContentUiMapper(),
    )

    private fun restored(state: AnalyticsUiState) = SavedStateHandle(mapOf("ui_state" to state))

    private fun fail(error: DataError) {
        coEvery { repository.getAnalyticsData(any()) } returns Result.Error(error)
    }

    @Test
    fun `Should show the current month When the first load succeeds`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(contentUi("2026-11"), viewModel.uiState.value.content)
    }

    @Test
    fun `Should force a fetch When first loading`() = runTest {
        createViewModel()
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.getAnalyticsData(forceRefresh = true) }
    }

    @Test
    fun `Should show the error state When the load fails`() = runTest {
        fail(DataError.NetworkError.SERVER_ERROR)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasError)
    }

    @Test
    fun `Should route to Connect Bank When consent has expired`() = runTest {
        fail(DataError.NetworkError.UNAUTHORIZED)
        val viewModel = createViewModel()

        viewModel.effect.test {
            assertEquals(AnalyticsEffect.NavigateToConnectBank, awaitItem())
        }
    }

    @Test
    fun `Should not load again When state with content is restored`() = runTest {
        createViewModel(savedStateHandle = restored(november))
        advanceUntilIdle()

        coVerify(exactly = 0) { repository.getAnalyticsData(any()) }
    }

    @Test
    fun `Should show another month When it is selected`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-10"))
        advanceUntilIdle()

        assertEquals("2026-10", viewModel.uiState.value.selectedMonthKey)
    }

    @Test
    fun `Should reuse the fetched history When switching month`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-10"))
        advanceUntilIdle()

        coVerify(exactly = 1) { repository.getAnalyticsData(forceRefresh = false) }
    }

    @Test
    fun `Should end on the last month tapped When tapped quickly`() = runTest {
        val viewModel = createViewModel()
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-10"))
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-08"))
        advanceUntilIdle()

        assertEquals("2026-08", viewModel.uiState.value.content?.monthKey)
    }

    @Test
    fun `Should clear the focus When the month changes`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(focused))
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-10"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.focusedCategory)
    }

    @Test
    fun `Should focus a category When it is tapped`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(november))
        viewModel.onAction(AnalyticsAction.CategoryTapped("Food"))
        advanceUntilIdle()

        assertEquals("Food", viewModel.uiState.value.focusedCategory)
    }

    @Test
    fun `Should clear the focus When the focused category is tapped again`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(focused))
        viewModel.onAction(AnalyticsAction.CategoryTapped("Food"))
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.focusedCategory)
    }

    @Test
    fun `Should clear the focus When the donut is tapped outside a segment`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(focused))
        viewModel.onAction(AnalyticsAction.CategoryFocusCleared)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.focusedCategory)
    }

    @Test
    fun `Should retry the month that failed`() = runTest {
        val viewModel = createViewModel(
            savedStateHandle = restored(AnalyticsUiState(hasError = true, selectedMonthKey = "2026-09")),
        )
        advanceUntilIdle()

        assertEquals("2026-09", viewModel.uiState.value.content?.monthKey)
    }

    @Test
    fun `Should remember the requested month When switching fails`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(november))
        fail(DataError.NetworkError.NO_INTERNET)
        viewModel.onAction(AnalyticsAction.MonthSelected("2026-10"))
        advanceUntilIdle()

        assertEquals(AnalyticsUiState(hasError = true, selectedMonthKey = "2026-10"), viewModel.uiState.value)
    }

    @Test
    fun `Should open Bills When the bills tile is tapped`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(november))
        viewModel.onAction(AnalyticsAction.BillsClicked)

        viewModel.effect.test {
            assertEquals(AnalyticsEffect.NavigateToBills, awaitItem())
        }
    }

    @Test
    fun `Should open Transactions When See all is tapped`() = runTest {
        val viewModel = createViewModel(savedStateHandle = restored(november))
        viewModel.onAction(AnalyticsAction.TransactionsClicked)

        viewModel.effect.test {
            assertEquals(AnalyticsEffect.NavigateToTransactions, awaitItem())
        }
    }
}
