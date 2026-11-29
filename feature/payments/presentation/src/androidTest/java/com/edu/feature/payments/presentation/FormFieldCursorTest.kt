package com.edu.feature.payments.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.edu.feature.payments.domain.usecase.NormaliseSortCodeUseCase
import com.edu.feature.payments.presentation.ui.FormField
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Regression test for the sort code cursor bug: the ViewModel rewrites typed digits
 * ("123" -> "12-3"), and the cursor must stay at the end so the next digit is appended.
 */
class FormFieldCursorTest {

    @get:Rule
    val rule = createComposeRule()

    private val normalise = NormaliseSortCodeUseCase()

    private fun typeDigits(digits: String): String {
        var text by mutableStateOf("")
        rule.setContent {
            FormField(
                value = text,
                hint = "00-00-00",
                onChange = { text = normalise(it) },
                numeric = true,
                tag = "sort_code",
            )
        }
        digits.forEach { rule.onNodeWithTag("sort_code").performTextInput(it.toString()) }
        rule.waitForIdle()
        return text
    }

    @Test
    fun typingDigitsOneByOneKeepsTheirOrderAcrossAutoInsertedDashes() = assertEquals("12-34-56", typeDigits("123456"))

    @Test
    fun aDigitBeyondTheCapIsNotLeftOnScreen() {
        typeDigits("1234567")

        rule.onNodeWithTag("sort_code")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("12-34-56")))
    }

    @Test
    fun typingMoreThanSixDigitsIsCappedAtSix() = assertEquals("12-34-56", typeDigits("12345678"))
}
