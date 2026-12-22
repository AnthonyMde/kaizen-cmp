package com.makapp.kaizen.feature.auth.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.accountEmailImeOptions
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.PlaceholderText
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_email_label
import kaizen.composeapp.generated.resources.feature_auth_email_malformed_error
import kaizen.composeapp.generated.resources.feature_auth_email_placeholder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EmailTextField(
    state: TextFieldState,
    error: UiText?,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    Column(modifier = modifier) {
        OutlinedTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentType = ContentType.Username + ContentType.EmailAddress },
            enabled = isEnabled,
            label = {
                Text(
                    text = stringResource(Res.string.feature_auth_email_label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            placeholder = {
                PlaceholderText(text = stringResource(Res.string.feature_auth_email_placeholder))
            },
            isError = error != null,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Email,
                imeAction = imeAction,
                platformImeOptions = accountEmailImeOptions,
            ),
            onKeyboardAction = onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = RoundedCornerShape(16.dp),
        )
        if (error != null) {
            FormErrorText(message = error.asString())
        }
    }
}

@Preview
@Composable
private fun EmailTextFieldErrorPreview() {
    PreviewTheme {
        EmailTextField(
            state = TextFieldState("anna@kaizen"),
            error = UiText.Resource(Res.string.feature_auth_email_malformed_error),
            imeAction = ImeAction.Next,
        )
    }
}
