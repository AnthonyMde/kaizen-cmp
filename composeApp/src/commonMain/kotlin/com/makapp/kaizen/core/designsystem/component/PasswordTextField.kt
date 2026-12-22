package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.newPasswordImeOptions
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_password_text_field_hide_description
import kaizen.composeapp.generated.resources.core_designsystem_password_text_field_show_description
import kaizen.composeapp.generated.resources.icon_visibility
import kaizen.composeapp.generated.resources.icon_visibility_off
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * @param isNewPassword makes the password manager offer a new password instead of a saved one.
 * @param rule what a new password must respect, shown until [error] takes its place.
 * @param onDone the keyboard's Done, which no longer closes the keyboard by itself.
 */
@Composable
fun PasswordTextField(
    state: TextFieldState,
    label: String,
    placeholder: String,
    error: String?,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    isNewPassword: Boolean = false,
    rule: String? = null,
) {
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        OutlinedSecureTextField(
            state = state,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentType =
                        if (isNewPassword) ContentType.NewPassword else ContentType.Password
                },
            enabled = isEnabled,
            label = {
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            placeholder = { PlaceholderText(text = placeholder) },
            trailingIcon = {
                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(
                        painter = painterResource(
                            if (isPasswordVisible) {
                                Res.drawable.icon_visibility
                            } else {
                                Res.drawable.icon_visibility_off
                            },
                        ),
                        contentDescription = stringResource(
                            if (isPasswordVisible) {
                                Res.string.core_designsystem_password_text_field_hide_description
                            } else {
                                Res.string.core_designsystem_password_text_field_show_description
                            },
                        ),
                    )
                }
            },
            isError = error != null,
            textObfuscationMode = if (isPasswordVisible) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.Hidden
            },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
                platformImeOptions = if (isNewPassword) newPasswordImeOptions else null,
            ),
            onKeyboardAction = { onDone() },
            shape = RoundedCornerShape(16.dp),
        )
        if (error != null) {
            FormErrorText(message = error)
        } else if (rule != null) {
            // No `maxLines`: a cut rule could not be followed.
            Text(
                text = rule,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview
@Composable
private fun PasswordTextFieldPreview() {
    PreviewTheme {
        PasswordTextField(
            state = TextFieldState("kaizen"),
            label = "Password",
            placeholder = "Strong password",
            error = null,
            onDone = {},
            rule = "At least 8 characters.",
        )
    }
}

@Preview
@Composable
private fun PasswordTextFieldErrorPreview() {
    PreviewTheme {
        PasswordTextField(
            state = TextFieldState(),
            label = "Password",
            placeholder = "Strong password",
            error = "Password field should not be empty.",
            onDone = {},
        )
    }
}
