package com.makapp.kaizen.feature.auth.ui.createprofile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.feature.auth.domain.AuthError
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import kotlin.random.Random
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(SavedStateHandleSaveableApi::class)
internal class CreateProfileViewModel(
    savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    private val sessionRepository: SessionRepository,
    private val uiStateConverter: CreateProfileUiStateConverter,
) : ViewModel() {

    val usernameField = savedStateHandle.saveable(
        key = "username",
        saver = TextFieldState.Saver,
        init = { TextFieldState() },
    )
    val displayNameField = savedStateHandle.saveable(
        key = "displayName",
        saver = TextFieldState.Saver,
        init = { TextFieldState() },
    )

    private val avatarIndex = savedStateHandle.getMutableStateFlow(
        key = "avatarIndex",
        initialValue = Random.nextInt(avatars.size),
    )

    private val username: String
        get() = usernameField.text.trim().toString()

    private val displayName: String
        get() = displayNameField.text.trim().toString()

    private val viewModelState = MutableStateFlow(CreateProfileViewModelState())

    val uiState: StateFlow<CreateProfileUiState> = combine(
        viewModelState,
        avatarIndex,
        snapshotFlow { username },
        snapshotFlow { displayName },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            avatarIndex = avatarIndex.value,
            username = username,
            displayName = displayName,
        ),
    )

    private val _events = Channel<CreateProfileEvent>(Channel.BUFFERED)
    val events: Flow<CreateProfileEvent> = _events.receiveAsFlow()

    fun onAction(action: CreateProfileAction) {
        when (action) {
            is CreateProfileAction.AvatarClicked -> avatarIndex.value = action.index
            CreateProfileAction.SubmitClicked -> createProfile()
            CreateProfileAction.SignOutClicked ->
                viewModelScope.launch { sessionRepository.signOut() }
        }
    }

    private fun createProfile() {
        val username = username
        val displayName = displayName

        if (viewModelState.value.isSubmitting) return

        viewModelState.update { it.copy(areFormErrorsShown = true) }
        if (getCreateProfileFormErrors(username, displayName).hasAny) {
            viewModelScope.launch { _events.send(CreateProfileEvent.FormRefused) }
            return
        }

        viewModelState.update { it.copy(isSubmitting = true, takenUsername = null) }
        viewModelScope.launch {
            val result = profileRepository.createProfile(
                username = username,
                displayName = displayName.ifEmpty { null },
                avatarIndex = avatarIndex.value,
            )

            // On a success the screen stays locked until `App()` replaces it.
            if (result is KResult.Failure) {
                viewModelState.update { it.copy(isSubmitting = false) }
                showCreationFailure(result.error, username)
            }
        }
    }

    private suspend fun showCreationFailure(error: KError, username: String) {
        if (error == AuthError.UsernameTaken) {
            viewModelState.update { it.copy(takenUsername = username) }
            _events.send(CreateProfileEvent.FormRefused)
        } else {
            _events.send(uiStateConverter.toErrorEvent(error))
        }
    }
}

/** @property takenUsername what the backend refused: the error leaves once the username changes. */
internal data class CreateProfileViewModelState(
    val areFormErrorsShown: Boolean = false,
    val isSubmitting: Boolean = false,
    val takenUsername: String? = null,
)

// region UiState, Action, Event

@Immutable
internal data class CreateProfileUiState(
    val avatarIndex: Int,
    val usernameError: UiText?,
    val displayNameError: UiText?,
    val isSubmitting: Boolean,
)

internal sealed interface CreateProfileAction {
    data class AvatarClicked(val index: Int) : CreateProfileAction
    data object SubmitClicked : CreateProfileAction
    data object SignOutClicked : CreateProfileAction
}

internal sealed interface CreateProfileEvent {
    data class ShowError(val message: UiText) : CreateProfileEvent

    /** A field has an error, maybe scrolled out of sight. */
    data object FormRefused : CreateProfileEvent
}

// endregion
