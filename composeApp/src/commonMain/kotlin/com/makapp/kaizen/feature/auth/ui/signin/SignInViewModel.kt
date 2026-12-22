package com.makapp.kaizen.feature.auth.ui.signin

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.AuthError
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.auth.ui.AuthDraftStore
import com.makapp.kaizen.feature.auth.ui.getEmailErrorOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SignInViewModel(
    private val sessionRepository: SessionRepository,
    authDraftStore: AuthDraftStore,
    private val uiStateConverter: SignInUiStateConverter,
) : ViewModel() {

    val emailField = authDraftStore.emailField
    val passwordField = TextFieldState()
    val passwordResetEmailField = TextFieldState()

    private val credentials: SignInCredentials
        get() = SignInCredentials(
            email = emailField.text.trim().toString(),
            password = passwordField.text.toString(),
        )

    private val passwordResetEmail: String
        get() = passwordResetEmailField.text.trim().toString()

    private val viewModelState = MutableStateFlow(SignInViewModelState())

    val uiState: StateFlow<SignInUiState> = combine(
        viewModelState,
        snapshotFlow { credentials },
        snapshotFlow { passwordResetEmail },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            credentials = credentials,
            passwordResetEmail = passwordResetEmail,
        ),
    )

    private val _events = Channel<SignInEvent>(Channel.BUFFERED)
    val events: Flow<SignInEvent> = _events.receiveAsFlow()

    // Sign-in is the root of the flow: leaving it ends the draft, or the next person to sign in on
    // this device finds the email of the previous one. Not cleared as soon as the sign-in succeeds:
    // the password manager still has to read the field to save it.
    override fun onCleared() {
        emailField.clearText()
    }

    fun onAction(action: SignInAction) {
        when (action) {
            SignInAction.SubmitClicked -> signIn()
            SignInAction.ForgotPasswordClicked -> openPasswordReset()
            SignInAction.PasswordResetConfirmed -> sendPasswordResetEmail()
            SignInAction.PasswordResetDismissed -> closePasswordReset()
            SignInAction.SignUpClicked -> Unit
        }
    }

    private fun signIn() {
        val credentials = credentials

        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(areFormErrorsShown = true) }
        if (getSignInFormErrors(credentials).hasAny) return

        viewModelState.update { it.copy(isSubmitting = true, refusedCredentials = null) }
        viewModelScope.launch {
            val result = sessionRepository.signIn(credentials.email, credentials.password)

            // On a success the screen stays locked until `App()` replaces it.
            if (result is KResult.Failure) {
                viewModelState.update { it.copy(isSubmitting = false) }
                showSignInFailure(result.error, credentials)
            }
        }
    }

    private suspend fun showSignInFailure(error: KError, credentials: SignInCredentials) {
        if (error == AuthError.WrongCredentials) {
            viewModelState.update { it.copy(refusedCredentials = credentials) }
        } else {
            _events.send(uiStateConverter.toErrorEvent(error))
        }
    }

    private fun openPasswordReset() {
        passwordResetEmailField.setTextAndPlaceCursorAtEnd(credentials.email)
        viewModelState.update { it.copy(passwordReset = PasswordReset.Form()) }
    }

    private fun closePasswordReset() {
        val form = viewModelState.value.passwordReset as? PasswordReset.Form

        // The answer to a request in progress would open the dialog again.
        if (form?.isSending == true) return

        viewModelState.update { it.copy(passwordReset = null) }
    }

    private fun sendPasswordResetEmail() {
        val email = passwordResetEmail
        val form = viewModelState.value.passwordReset as? PasswordReset.Form

        if (form == null || form.isSending) return

        if (getEmailErrorOrNull(email) != null) {
            viewModelState.update {
                it.copy(passwordReset = PasswordReset.Form(isEmailErrorShown = true))
            }
            return
        }

        viewModelState.update { it.copy(passwordReset = PasswordReset.Form(isSending = true)) }
        viewModelScope.launch {
            val passwordReset = when (val result = sessionRepository.sendPasswordResetEmail(email)) {
                is KResult.Success -> PasswordReset.Sent(email)
                is KResult.Failure -> PasswordReset.Form(sendError = result.error)
            }

            viewModelState.update { it.copy(passwordReset = passwordReset) }
        }
    }
}

internal data class SignInViewModelState(
    val areFormErrorsShown: Boolean = false,
    val isSubmitting: Boolean = false,
    val refusedCredentials: SignInCredentials? = null,
    val passwordReset: PasswordReset? = null,
)

internal data class SignInCredentials(val email: String, val password: String)

internal sealed interface PasswordReset {
    data class Form(
        val isEmailErrorShown: Boolean = false,
        val isSending: Boolean = false,
        val sendError: KError? = null,
    ) : PasswordReset

    data class Sent(val email: String) : PasswordReset
}

// region UiState, Action, Event

@Immutable
internal data class SignInUiState(
    val emailError: UiText?,
    val passwordError: UiText?,
    val credentialsError: UiText?,
    val isSubmitting: Boolean,
    val passwordReset: PasswordResetState?,
)

@Immutable
internal sealed interface PasswordResetState {
    data class Form(
        val emailError: UiText?,
        val sendError: UiText?,
        val isSending: Boolean,
    ) : PasswordResetState

    data class Sent(val message: UiText) : PasswordResetState
}

internal sealed interface SignInAction {
    data object SubmitClicked : SignInAction
    data object SignUpClicked : SignInAction
    data object ForgotPasswordClicked : SignInAction
    data object PasswordResetConfirmed : SignInAction
    data object PasswordResetDismissed : SignInAction
}

internal sealed interface SignInEvent {
    data class ShowError(val message: UiText) : SignInEvent
}

// endregion
