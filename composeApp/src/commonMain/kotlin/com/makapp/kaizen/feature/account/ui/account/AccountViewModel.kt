package com.makapp.kaizen.feature.account.ui.account

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.AuthError
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.friends.domain.FriendsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class AccountViewModel(
    private val sessionRepository: SessionRepository,
    profileRepository: ProfileRepository,
    friendsRepository: FriendsRepository,
    private val uiStateConverter: AccountUiStateConverter,
) : ViewModel() {

    val deletePasswordField = TextFieldState()

    private val password: String
        get() = deletePasswordField.text.toString()

    private val profile = profileRepository.observeProfile().toObserved()

    private val receivedRequests = friendsRepository.observeReceivedRequests().toObserved()

    private val viewModelState = MutableStateFlow(AccountViewModelState())

    val uiState: StateFlow<AccountUiState> = combine(
        viewModelState,
        profile,
        receivedRequests,
        snapshotFlow { password },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            profile = Observed(),
            receivedRequests = Observed(),
            password = password,
        ),
    )

    private val _events = Channel<AccountEvent>(Channel.BUFFERED)
    val events: Flow<AccountEvent> = _events.receiveAsFlow()

    fun onAction(action: AccountAction) {
        when (action) {
            AccountAction.SignOutClicked ->
                viewModelState.update { it.copy(dialog = AccountDialog.SignOut()) }
            AccountAction.SignOutConfirmed -> signOut()
            AccountAction.DeleteAccountClicked -> openAccountDeletion()
            AccountAction.DeleteAccountConfirmed -> deleteAccount()
            AccountAction.DialogDismissed -> closeDialog()
            AccountAction.OpenLinkFailed ->
                viewModelScope.launch { _events.send(uiStateConverter.openLinkFailedEvent) }
            AccountAction.ContactClicked -> writeToUs()
            AccountAction.OpenEmailFailed ->
                viewModelState.update { it.copy(isMailAppMissing = true) }
            AccountAction.BackClicked,
            AccountAction.ProfileClicked,
            AccountAction.CreateChallengeClicked,
            AccountAction.FriendsClicked,
            AccountAction.ArchivesClicked,
            AccountAction.TermsClicked,
            AccountAction.PrivacyPolicyClicked,
            -> Unit
        }
    }

    private fun writeToUs() {
        // A mail app may have been installed since the last try.
        viewModelState.update { it.copy(isMailAppMissing = false) }
        viewModelScope.launch { _events.send(AccountEvent.OpenEmail) }
    }

    private fun signOut() {
        val dialog = viewModelState.value.dialog as? AccountDialog.SignOut

        if (dialog == null || dialog.isSigningOut) return

        viewModelState.update { it.copy(dialog = AccountDialog.SignOut(isSigningOut = true)) }
        viewModelScope.launch { sessionRepository.signOut() }
    }

    private fun openAccountDeletion() {
        deletePasswordField.clearText()
        viewModelState.update { it.copy(dialog = AccountDialog.DeleteAccount()) }
    }

    private fun deleteAccount() {
        val password = password
        val dialog = viewModelState.value.dialog as? AccountDialog.DeleteAccount

        if (dialog == null || dialog.isDeleting) return

        if (password.isEmpty()) {
            showDeletion(AccountDialog.DeleteAccount(areFormErrorsShown = true))
            return
        }

        showDeletion(AccountDialog.DeleteAccount(areFormErrorsShown = true, isDeleting = true))
        viewModelScope.launch {
            val result = sessionRepository.deleteAccount(password)

            // On a success the screen stays locked until `App()` replaces it.
            if (result is KResult.Failure) showDeletionFailure(result.error, password)
        }
    }

    private fun showDeletionFailure(error: KError, password: String) {
        val dialog = if (error == AuthError.WrongCredentials) {
            AccountDialog.DeleteAccount(areFormErrorsShown = true, refusedPassword = password)
        } else {
            AccountDialog.DeleteAccount(areFormErrorsShown = true, error = error)
        }

        showDeletion(dialog)
    }

    private fun showDeletion(dialog: AccountDialog.DeleteAccount) {
        viewModelState.update { it.copy(dialog = dialog) }
    }

    private fun closeDialog() {
        val isRunning = when (val dialog = viewModelState.value.dialog) {
            is AccountDialog.SignOut -> dialog.isSigningOut
            is AccountDialog.DeleteAccount -> dialog.isDeleting
            null -> false
        }

        if (isRunning) return

        deletePasswordField.clearText()
        viewModelState.update { it.copy(dialog = null) }
    }
}

internal data class AccountViewModelState(
    val dialog: AccountDialog? = null,
    val isMailAppMissing: Boolean = false,
)

internal sealed interface AccountDialog {
    data class SignOut(val isSigningOut: Boolean = false) : AccountDialog

    data class DeleteAccount(
        val areFormErrorsShown: Boolean = false,
        val isDeleting: Boolean = false,
        val refusedPassword: String? = null,
        val error: KError? = null,
    ) : AccountDialog
}

// region UiState, Action, Event

@Immutable
internal data class AccountUiState(
    val profile: AccountProfile?,
    val isOffline: Boolean,
    val profileError: UiText?,
    val friendRequestCount: Int?,
    val mailAppMissingMessage: UiText?,
    val dialog: AccountDialogState?,
    val appVersion: UiText,
)

@Immutable
internal data class AccountProfile(
    val avatarIndex: Int,
    val name: UiText,
    val username: UiText,
)

@Immutable
internal sealed interface AccountDialogState {
    data class SignOut(val isSigningOut: Boolean) : AccountDialogState

    data class DeleteAccount(
        val passwordError: UiText?,
        val error: UiText?,
        val isDeleting: Boolean,
    ) : AccountDialogState
}

internal sealed interface AccountAction {
    data object BackClicked : AccountAction
    data object ProfileClicked : AccountAction
    data object CreateChallengeClicked : AccountAction
    data object FriendsClicked : AccountAction
    data object ArchivesClicked : AccountAction
    data object TermsClicked : AccountAction
    data object PrivacyPolicyClicked : AccountAction
    data object ContactClicked : AccountAction
    data object OpenLinkFailed : AccountAction
    data object OpenEmailFailed : AccountAction
    data object SignOutClicked : AccountAction
    data object SignOutConfirmed : AccountAction
    data object DeleteAccountClicked : AccountAction
    data object DeleteAccountConfirmed : AccountAction
    data object DialogDismissed : AccountAction
}

internal sealed interface AccountEvent {
    data class ShowError(val message: UiText) : AccountEvent

    data object OpenEmail : AccountEvent
}

// endregion
