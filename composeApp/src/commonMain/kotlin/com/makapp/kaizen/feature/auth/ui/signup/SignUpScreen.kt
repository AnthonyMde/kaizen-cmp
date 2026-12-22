package com.makapp.kaizen.feature.auth.ui.signup

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.PasswordTextField
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.auth.ui.AuthFormLayout
import com.makapp.kaizen.feature.auth.ui.EmailTextField
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_privacy_policy_url
import kaizen.composeapp.generated.resources.core_designsystem_terms_url
import kaizen.composeapp.generated.resources.feature_auth_password_label
import kaizen.composeapp.generated.resources.feature_auth_password_placeholder
import kaizen.composeapp.generated.resources.feature_auth_sign_up_button
import kaizen.composeapp.generated.resources.feature_auth_sign_up_legal_notice
import kaizen.composeapp.generated.resources.feature_auth_sign_up_legal_notice_privacy_policy
import kaizen.composeapp.generated.resources.feature_auth_sign_up_legal_notice_terms
import kaizen.composeapp.generated.resources.feature_auth_sign_up_sign_in_button
import kaizen.composeapp.generated.resources.feature_auth_sign_up_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SignUpScreen(
    onBackToSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignUpViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current
    val uriHandler = LocalUriHandler.current
    val termsUrl = stringResource(Res.string.core_designsystem_terms_url)
    val privacyPolicyUrl = stringResource(Res.string.core_designsystem_privacy_policy_url)
    val openLink = { url: String ->
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            // Android has no app to open it with.
            viewModel.onAction(SignUpAction.OpenLinkFailed)
        }
    }

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is SignUpEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
        }
    }

    SignUpContent(
        state = state,
        emailField = viewModel.emailField,
        passwordField = viewModel.passwordField,
        onAction = { action ->
            when (action) {
                SignUpAction.SignInClicked -> onBackToSignIn()
                SignUpAction.TermsClicked -> openLink(termsUrl)
                SignUpAction.PrivacyPolicyClicked -> openLink(privacyPolicyUrl)
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun SignUpContent(
    state: SignUpUiState,
    emailField: TextFieldState,
    passwordField: TextFieldState,
    onAction: (SignUpAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onAction(SignUpAction.SubmitClicked)
    }

    AuthFormLayout(
        title = stringResource(Res.string.feature_auth_sign_up_title),
        modifier = modifier,
    ) {
        EmailTextField(
            state = emailField,
            error = state.emailError,
            imeAction = ImeAction.Next,
            isEnabled = !state.isSubmitting,
        )
        Spacer(Modifier.height(4.dp))
        PasswordTextField(
            state = passwordField,
            label = stringResource(Res.string.feature_auth_password_label),
            placeholder = stringResource(Res.string.feature_auth_password_placeholder),
            error = state.passwordError?.asString(),
            onDone = submit,
            isEnabled = !state.isSubmitting,
            isNewPassword = true,
            rule = state.passwordRule.asString(),
        )
        Spacer(Modifier.height(32.dp))
        LoadingButton(
            label = stringResource(Res.string.feature_auth_sign_up_button),
            onClick = submit,
            isLoading = state.isSubmitting,
            shouldShrinkToText = true,
        )
        Spacer(Modifier.height(8.dp))
        LegalNotice(onAction = onAction)
        Spacer(Modifier.height(16.dp))
        TextButton(
            onClick = { onAction(SignUpAction.SignInClicked) },
            enabled = !state.isSubmitting,
        ) {
            Text(
                text = stringResource(Res.string.feature_auth_sign_up_sign_in_button),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LegalNotice(
    onAction: (SignUpAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val terms = stringResource(Res.string.feature_auth_sign_up_legal_notice_terms)
    val privacyPolicy = stringResource(Res.string.feature_auth_sign_up_legal_notice_privacy_policy)
    val notice = stringResource(Res.string.feature_auth_sign_up_legal_notice, terms, privacyPolicy)
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
    )

    // No `maxLines`: a cut notice would hide what the user accepts.
    Text(
        text = buildAnnotatedString {
            append(notice)
            addLink(notice, terms, linkStyle) { onAction(SignUpAction.TermsClicked) }
            addLink(notice, privacyPolicy, linkStyle) { onAction(SignUpAction.PrivacyPolicyClicked) }
        },
        modifier = modifier,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun AnnotatedString.Builder.addLink(
    notice: String,
    linkText: String,
    style: SpanStyle,
    onClick: () -> Unit,
) {
    val start = notice.indexOf(linkText)

    addLink(
        clickable = LinkAnnotation.Clickable(
            tag = linkText,
            styles = TextLinkStyles(style),
            linkInteractionListener = { onClick() },
        ),
        start = start,
        end = start + linkText.length,
    )
}

@Preview
@Composable
private fun SignUpContentPreview() {
    PreviewTheme {
        SignUpContent(
            state = SignUpUiState(
                emailError = null,
                passwordRule = UiText.Raw("At least 8 characters."),
                passwordError = null,
                isSubmitting = false,
            ),
            emailField = TextFieldState(),
            passwordField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun SignUpContentErrorPreview() {
    PreviewTheme {
        SignUpContent(
            state = SignUpUiState(
                emailError = UiText.Raw("An account already uses this email. Sign in instead."),
                passwordRule = UiText.Raw("At least 8 characters."),
                passwordError = UiText.Raw("Your password should be at least 8 characters long."),
                isSubmitting = false,
            ),
            emailField = TextFieldState("anna@kaizen.test"),
            passwordField = TextFieldState("kaizen"),
            onAction = {},
        )
    }
}
