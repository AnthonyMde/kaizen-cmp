package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.component.LimitedTextField
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.challenge.domain.Challenge

@Composable
internal fun StepTextForm(
    info: String,
    placeholder: String,
    field: TextFieldState,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // No `maxLines`: a cut advice helps nobody, and the screen scrolls.
        Text(
            text = info,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.tertiaryContainer)
                .padding(16.dp),
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            style = MaterialTheme.typography.bodyMedium,
        )
        LimitedTextField(
            state = field,
            maxLength = Challenge.MAX_TEXT_LENGTH,
            placeholder = placeholder,
            isEnabled = isEnabled,
            // Taller, the field and its counter no longer fit between the offline banner and the
            // keyboard of a small screen at a large font scale. Past that, the text scrolls inside.
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
        )
    }
}

@Preview
@Composable
private fun StepTextFormPreview() {
    PreviewTheme {
        StepTextForm(
            info = "Kaizen is a 365-day adventure.\nSet a realistic daily minimum.",
            placeholder = "Example (reading): \"I must read at least one page each day.\"",
            field = TextFieldState(),
        )
    }
}
