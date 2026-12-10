package com.edu.core.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

class EndCursorField(val value: TextFieldValue, val onValueChange: (TextFieldValue) -> Unit)

/**
 * State for a text field whose text belongs to the ViewModel, which may rewrite or reject what
 * was typed. The field always shows [value]; only the cursor and selection are kept here. When
 * [value] differs from the typed text (an inserted dash, a capped or rejected character, a quick
 * amount, restored state) the cursor goes to the end, so the next character is appended.
 * The plain String overload of BasicTextField would leave it at the start.
 */
@Composable
fun rememberEndCursorField(value: String, onChange: (String) -> Unit): EndCursorField {
    var typed by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (typed.text == value) typed else TextFieldValue(value, TextRange(value.length))
    return EndCursorField(shown) { updated ->
        val textChanged = updated.text != shown.text
        typed = updated
        if (textChanged) onChange(updated.text)
    }
}
