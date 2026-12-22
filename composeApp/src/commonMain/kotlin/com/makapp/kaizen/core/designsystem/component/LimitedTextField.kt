package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.maxTextLength
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme

/** Cuts what would pass [maxLength], and counts the characters below the field. */
@Composable
fun LimitedTextField(
    state: TextFieldState,
    maxLength: Int,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    error: String? = null,
    isEnabled: Boolean = true,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            enabled = isEnabled,
            label = label?.let {
                {
                    Text(
                        text = it,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            placeholder = placeholder?.let { { PlaceholderText(text = it) } },
            isError = error != null,
            inputTransformation = CutToMaxLength(maxLength),
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            shape = RoundedCornerShape(16.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, alignment = Alignment.End),
        ) {
            if (error != null) {
                FormErrorText(
                    message = error,
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp),
                )
            }
            Text(
                text = "${state.text.length}/$maxLength",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/**
 * `InputTransformation.maxLength` refuses a paste as a whole when it is too long: nothing happens, and
 * nothing says why.
 */
private data class CutToMaxLength(private val maxLength: Int) : InputTransformation {

    override fun SemanticsPropertyReceiver.applySemantics() {
        maxTextLength = maxLength
    }

    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val excess = length - maxLength

        if (excess <= 0) return

        val inserted = if (changes.changeCount == 1) changes.getRange(0) else null
        if (inserted == null || inserted.length < excess) {
            revertAllChanges()
            return
        }

        // The end of what was added, not of the text: what was already written stays.
        val cutStart = inserted.max - excess
        // Half of an emoji would show as an unknown character.
        val isInsideEmoji = cutStart > inserted.min && charAt(cutStart - 1).isHighSurrogate()
        delete(if (isInsideEmoji) cutStart - 1 else cutStart, inserted.max)
    }
}

@Preview
@Composable
private fun LimitedTextFieldPreview() {
    PreviewTheme {
        LimitedTextField(
            state = TextFieldState("Run every morning"),
            maxLength = 20,
            label = "Name",
        )
    }
}

@Preview
@Composable
private fun LimitedTextFieldErrorPreview() {
    PreviewTheme {
        LimitedTextField(
            state = TextFieldState(),
            maxLength = 20,
            placeholder = "Run every morning",
            error = "You must give your kaizen a name.",
        )
    }
}
