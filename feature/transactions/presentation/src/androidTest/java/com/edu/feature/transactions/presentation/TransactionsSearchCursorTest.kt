package com.edu.feature.transactions.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.edu.core.presentation.designsystem.ClearSpendTheme
import com.edu.feature.transactions.presentation.list.TransactionsAction
import com.edu.feature.transactions.presentation.list.TransactionsContent
import com.edu.feature.transactions.presentation.list.TransactionsTestTags
import com.edu.feature.transactions.presentation.list.TransactionsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** A restored search query must keep the cursor at the end, or typing goes to the front. */
class TransactionsSearchCursorTest {

    @get:Rule
    val rule = createComposeRule()

    private var state by mutableStateOf(TransactionsUiState(query = "tes"))

    @Test
    fun typingAfterARestoredQueryAppends() {
        rule.setContent {
            ClearSpendTheme {
                TransactionsContent(state) { action ->
                    if (action is TransactionsAction.QueryChanged) state = state.copy(query = action.query)
                }
            }
        }

        rule.onNodeWithTag(TransactionsTestTags.SEARCH).performTextInput("c")
        rule.waitForIdle()

        assertEquals("tesc", state.query)
    }
}
