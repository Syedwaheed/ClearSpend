package com.edu.feature.payments.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.edu.core.presentation.designsystem.ClearSpendTheme
import com.edu.feature.payments.domain.usecase.SanitiseAmountInputUseCase
import com.edu.feature.payments.presentation.model.SendMoneyStep
import com.edu.feature.payments.presentation.ui.AmountStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * The amount can be filled in by something other than typing (Back from Confirm, process-death
 * restore, a quick-amount chip). The cursor must then sit at the end, or the next digit is
 * added to the front and changes how much is paid.
 */
class AmountFieldCursorTest {

    @get:Rule
    val rule = createComposeRule()

    private val sanitise = SanitiseAmountInputUseCase()

    private var state by mutableStateOf(SendMoneyUiState(step = SendMoneyStep.AMOUNT))

    private fun showAmountStep() = rule.setContent {
        ClearSpendTheme {
            AmountStep(state) { action ->
                when (action) {
                    is SendMoneyAction.AmountChanged -> state = state.copy(amountInput = sanitise(action.value))
                    is SendMoneyAction.QuickAmountClicked -> state = state.copy(amountInput = action.value)
                    else -> Unit
                }
            }
        }
    }

    @Test
    fun typingAfterAnAlreadyFilledAmountAppendsTheDigit() {
        state = state.copy(amountInput = "20")
        showAmountStep()

        rule.onNodeWithTag("amount_input").performTextInput("5")
        rule.waitForIdle()

        assertEquals("205", state.amountInput)
    }

    @Test
    fun typingAfterAQuickAmountAppendsTheDigit() {
        showAmountStep()
        rule.onNodeWithText("£50").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("amount_input").performTextInput("5")
        rule.waitForIdle()

        assertEquals("505", state.amountInput)
    }

    @Test
    fun aRejectedKeystrokeIsNotLeftOnScreen() {
        state = state.copy(amountInput = "20.55")
        showAmountStep()

        rule.onNodeWithTag("amount_input").performTextInput("x")
        rule.waitForIdle()

        rule.onNodeWithTag("amount_input")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("20.55")))
    }
}
