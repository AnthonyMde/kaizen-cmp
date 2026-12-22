package com.makapp.kaizen.feature.auth.ui.signup

import androidx.compose.foundation.text.input.TextFieldState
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SignUpViewModel(
    private val sessionRepository: SessionRepository,
    authDraftStore: AuthDraftStore,
    private val uiStateConverter: SignUpUiStateConverter,
) : ViewModel() {

    val emailField = authDraftStore.emailField
    val passwordField = TextFieldState()

    private val email: String
        get() = emailField.text.trim().toString()

    private val password: String
        get() = passwordField.text.toString()

    private val viewModelState = MutableStateFlow(SignUpViewModelState())

    val uiState: StateFlow<SignUpUiState> = combine(
        viewModelState,
        snapshotFlow { email },
        snapshotFlow { password },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            email = email,
            password = password,
        ),
    )

    private val _events = Channel<SignUpEvent>(Channel.BUFFERED)
    val events: Flow<SignUpEvent> = _events.receiveAsFlow()

    fun onAction(action: SignUpAction) {
        when (action) {
            SignUpAction.SubmitClicked -> signUp()
            SignUpAction.OpenLinkFailed ->
                viewModelScope.launch { _events.send(uiStateConverter.openLinkFailedEvent) }
            SignUpAction.TermsClicked,
            SignUpAction.PrivacyPolicyClicked,
            SignUpAction.SignInClicked,
            -> Unit
        }
    }

    private fun signUp() {
        val email = email
        val password = password

        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(areFormErrorsShown = true) }
        if (getSignUpFormErrors(email, password).hasAny) return

        viewModelState.update { it.copy(isSubmitting = true, alreadyUsedEmail = null) }
        viewModelScope.launch {
            val result = sessionRepository.signUp(email, password)

            // On a success the screen stays locked until `App()` replaces it.
            if (result is KResult.Failure) {
                viewModelState.update { it.copy(isSubmitting = false) }
                showSignUpFailure(result.error, email)
            }
        }
    }

    private suspend fun showSignUpFailure(error: KError, email: String) {
        if (error == AuthError.EmailAlreadyUsed) {
            viewModelState.update { it.copy(alreadyUsedEmail = email) }
        } else {
            _events.send(uiStateConverter.toErrorEvent(error))
        }
    }
}

/** @property alreadyUsedEmail what the backend refused: the error leaves once the email changes. */
internal data class SignUpViewModelState(
    val areFormErrorsShown: Boolean = false,
    val isSubmitting: Boolean = false,
    val alreadyUsedEmail: String? = null,
)

// region UiState, Action, Event

@Immutable
internal data class SignUpUiState(
    val emailError: UiText?,
    val passwordRule: UiText,
    val passwordError: UiText?,
    val isSubmitting: Boolean,
)

internal sealed interface SignUpAction {
    data object SubmitClicked : SignUpAction
    data object SignInClicked : SignUpAction
    data object TermsClicked : SignUpAction
    data object PrivacyPolicyClicked : SignUpAction
    data object OpenLinkFailed : SignUpAction
}

internal sealed interface SignUpEvent {
    data class ShowError(val message: UiText) : SignUpEvent
}

// endregion
