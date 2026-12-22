package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme

/** A field of the profile. [support] shows until [error] takes its place. */
@Composable
fun ProfileTextField(
    state: TextFieldState,
    label: String,
    support: String,
    error: UiText?,
    isEnabled: Boolean,
    keyboardOptions: KeyboardOptions,
    inputTransformation: InputTransformation? = null,
) {
    TextField(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = if (error != null) {
            { Icon(imageVector = Icons.Default.Warning, contentDescription = null) }
        } else {
            null
        },
        // No `maxLines`: a cut error would hide what to fix.
        supportingText = { Text(text = error?.asString() ?: support) },
        isError = error != null,
        inputTransformation = inputTransformation,
        keyboardOptions = keyboardOptions,
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = RoundedCornerShape(8.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent,
        ),
    )
}

@Preview
@Composable
private fun ProfileTextFieldPreview() {
    PreviewTheme {
        ProfileTextField(
            state = TextFieldState("Anna Martin"),
            label = "Display name",
            support = "What others will see (optional).",
            error = null,
            isEnabled = true,
            keyboardOptions = KeyboardOptions.Default,
        )
    }
}
