package com.makapp.kaizen.feature.account.ui.profile

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(SavedStateHandleSaveableApi::class)
internal class ProfileViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val profileRepository: ProfileRepository,
    private val uiStateConverter: ProfileUiStateConverter,
) : ViewModel() {

    val displayNameField = savedStateHandle.saveable(
        key = "displayName",
        saver = TextFieldState.Saver,
        init = { TextFieldState() },
    )

    private val pickedAvatarIndex = savedStateHandle.getMutableStateFlow<Int?>(
        key = "pickedAvatarIndex",
        initialValue = null,
    )

    private val isFormFilled = savedStateHandle.getMutableStateFlow(
        key = "isFormFilled",
        initialValue = false,
    )

    private val displayName: String
        get() = displayNameField.text.trim().toString()

    private val profile: StateFlow<Observed<Profile>> = profileRepository.observeProfile()
        .toObserved()
        .stateInWhileSubscribed(viewModelScope, initialValue = Observed())

    private val viewModelState = MutableStateFlow(ProfileViewModelState())

    private val hasChanges: Boolean
        get() = hasUnsavedChanges(
            profile = profile.value.value,
            isFormFilled = isFormFilled.value,
            displayName = displayName,
            pickedAvatarIndex = pickedAvatarIndex.value,
        )

    val uiState: StateFlow<ProfileUiState> = combine(
        viewModelState,
        profile,
        isFormFilled,
        pickedAvatarIndex,
        snapshotFlow { displayName },
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            profile = profile.value,
            isFormFilled = isFormFilled.value,
            pickedAvatarIndex = pickedAvatarIndex.value,
            displayName = displayName,
        ),
    )

    private val _events = Channel<ProfileEvent>(Channel.BUFFERED)
    val events: Flow<ProfileEvent> = _events.receiveAsFlow()

    init {
        viewModelScope.launch { fillForm() }
    }

    fun onAction(action: ProfileAction) {
        when (action) {
            is ProfileAction.AvatarClicked -> pickedAvatarIndex.value = action.index
            ProfileAction.SaveClicked -> save()
            ProfileAction.BackClicked -> leave()
            ProfileAction.DiscardConfirmed -> discardChanges()
            ProfileAction.DiscardDismissed ->
                viewModelState.update { it.copy(leaveStep = LeaveStep.Editing) }
        }
    }

    private suspend fun fillForm() {
        // A restored form holds what the user was typing.
        if (isFormFilled.value) return

        val loadedProfile = profile.mapNotNull { it.value }.first()

        displayNameField.setTextAndPlaceCursorAtEnd(loadedProfile.displayName.orEmpty())
        isFormFilled.value = true
    }

    private fun save() {
        val displayName = displayName
        val profile = profile.value.value

        if (viewModelState.value.isSaving) return
        if (profile == null || !hasChanges) return

        viewModelState.update { it.copy(areFormErrorsShown = true) }
        if (getProfileFormErrors(displayName).hasAny) {
            viewModelScope.launch { _events.send(ProfileEvent.FormRefused) }
            return
        }

        viewModelState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = profileRepository.updateProfile(
                displayName = displayName.ifEmpty { null },
                avatarIndex = pickedAvatarIndex.value ?: profile.avatarIndex,
            )

            viewModelState.update { it.copy(isSaving = false) }
            val event = when (result) {
                is KResult.Success -> uiStateConverter.savedEvent
                is KResult.Failure -> uiStateConverter.toErrorEvent(result.error)
            }

            _events.send(event)
        }
    }

    private fun leave() {
        // The change is sent and will complete: nothing to discard, and a failure would be lost with
        // the screen.
        if (viewModelState.value.isSaving) return
        // Changes just discarded are still in the fields: asking again would pop a second screen.
        if (viewModelState.value.leaveStep == LeaveStep.Leaving) return

        if (hasChanges) {
            viewModelState.update { it.copy(leaveStep = LeaveStep.ConfirmationAsked) }
        } else {
            close()
        }
    }

    private fun discardChanges() {
        // A second tap on the dialog would close the screen below too.
        if (viewModelState.value.leaveStep != LeaveStep.ConfirmationAsked) return

        viewModelState.update { it.copy(leaveStep = LeaveStep.Leaving) }
        close()
    }

    private fun close() {
        viewModelScope.launch { _events.send(ProfileEvent.Closed) }
    }
}

internal data class ProfileViewModelState(
    val areFormErrorsShown: Boolean = false,
    val isSaving: Boolean = false,
    val leaveStep: LeaveStep = LeaveStep.Editing,
)

internal enum class LeaveStep { Editing, ConfirmationAsked, Leaving }

// region UiState, Action, Event

@Immutable
internal data class ProfileUiState(
    val identity: ProfileIdentity?,
    val isOffline: Boolean,
    val loadError: UiText?,
    val displayNameError: UiText?,
    val isFormEnabled: Boolean,
    val isSaveEnabled: Boolean,
    val shouldConfirmLeaving: Boolean,
    val isSaving: Boolean,
    val isDiscardDialogShown: Boolean,
)

@Immutable
internal data class ProfileIdentity(
    val username: UiText,
    val selectedAvatarIndex: Int,
)

internal sealed interface ProfileAction {
    data class AvatarClicked(val index: Int) : ProfileAction
    data object SaveClicked : ProfileAction
    data object BackClicked : ProfileAction
    data object DiscardConfirmed : ProfileAction
    data object DiscardDismissed : ProfileAction
}

internal sealed interface ProfileEvent {
    data class ShowSuccess(val message: UiText) : ProfileEvent
    data class ShowError(val message: UiText) : ProfileEvent

    /** A field has an error, maybe scrolled out of sight. */
    data object FormRefused : ProfileEvent

    data object Closed : ProfileEvent
}

// endregion
