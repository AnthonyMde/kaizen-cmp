package com.makapp.kaizen.feature.account.ui.profile

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.domain.Profile
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_account_profile_display_name_too_long_error
import kaizen.composeapp.generated.resources.feature_account_profile_saved_message
import kotlinx.collections.immutable.persistentListOf

internal class ProfileUiStateConverter {

    val savedEvent: ProfileEvent =
        ProfileEvent.ShowSuccess(UiText.Resource(Res.string.feature_account_profile_saved_message))

    fun toUiState(
        viewModelState: ProfileViewModelState,
        profile: Observed<Profile>,
        isFormFilled: Boolean,
        pickedAvatarIndex: Int?,
        displayName: String,
    ): ProfileUiState {
        val formErrors =
            if (viewModelState.areFormErrorsShown) getProfileFormErrors(displayName) else null
        val hasChanges = hasUnsavedChanges(
            profile = profile.value,
            isFormFilled = isFormFilled,
            displayName = displayName,
            pickedAvatarIndex = pickedAvatarIndex,
        )

        return ProfileUiState(
            identity = profile.value?.let {
                ProfileIdentity(
                    username = UiText.Raw("@${it.username}"),
                    selectedAvatarIndex = pickedAvatarIndex ?: it.avatarIndex,
                )
            },
            isOffline = profile.error == CommonError.NetworkUnreachable,
            loadError = when (val error = profile.error) {
                null, CommonError.NetworkUnreachable -> null
                else -> error.toUiText()
            },
            displayNameError = if (formErrors?.isDisplayNameTooLong == true) {
                UiText.Resource(
                    res = Res.string.feature_account_profile_display_name_too_long_error,
                    args = persistentListOf(Profile.MAX_DISPLAY_NAME_LENGTH),
                )
            } else {
                null
            },
            isFormEnabled = isFormFilled && !viewModelState.isSaving,
            isSaveEnabled = profile.value != null && hasChanges,
            shouldConfirmLeaving = viewModelState.leaveStep != LeaveStep.Leaving && hasChanges,
            isSaving = viewModelState.isSaving,
            isDiscardDialogShown = viewModelState.leaveStep == LeaveStep.ConfirmationAsked,
        )
    }

    fun toErrorEvent(error: KError): ProfileEvent = ProfileEvent.ShowError(error.toUiText())
}
