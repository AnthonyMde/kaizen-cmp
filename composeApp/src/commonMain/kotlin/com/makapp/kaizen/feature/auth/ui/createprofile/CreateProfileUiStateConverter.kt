package com.makapp.kaizen.feature.auth.ui.createprofile

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.domain.Profile
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_create_profile_display_name_too_long_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_doubled_separator_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_empty_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_forbidden_character_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_separator_at_end_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_taken_error
import kaizen.composeapp.generated.resources.feature_auth_create_profile_username_too_long_error
import kotlinx.collections.immutable.persistentListOf

internal class CreateProfileUiStateConverter {

    fun toUiState(
        viewModelState: CreateProfileViewModelState,
        avatarIndex: Int,
        username: String,
        displayName: String,
    ): CreateProfileUiState {
        val formErrors = if (viewModelState.areFormErrorsShown) {
            getCreateProfileFormErrors(username, displayName)
        } else {
            null
        }

        return CreateProfileUiState(
            avatarIndex = avatarIndex,
            usernameError = if (viewModelState.takenUsername == username) {
                UiText.Resource(Res.string.feature_auth_create_profile_username_taken_error)
            } else {
                formErrors?.usernameError?.toUiText()
            },
            displayNameError = if (formErrors?.isDisplayNameTooLong == true) {
                UiText.Resource(
                    res = Res.string.feature_auth_create_profile_display_name_too_long_error,
                    args = persistentListOf(Profile.MAX_DISPLAY_NAME_LENGTH),
                )
            } else {
                null
            },
            isSubmitting = viewModelState.isSubmitting,
        )
    }

    fun toErrorEvent(error: KError): CreateProfileEvent =
        CreateProfileEvent.ShowError(error.toUiText())

    private fun UsernameError.toUiText(): UiText = when (this) {
        UsernameError.Empty ->
            UiText.Resource(Res.string.feature_auth_create_profile_username_empty_error)
        UsernameError.TooLong -> UiText.Resource(
            res = Res.string.feature_auth_create_profile_username_too_long_error,
            args = persistentListOf(Profile.MAX_USERNAME_LENGTH),
        )
        UsernameError.ForbiddenCharacter -> UiText.Resource(
            Res.string.feature_auth_create_profile_username_forbidden_character_error,
        )
        UsernameError.DoubledSeparator -> UiText.Resource(
            Res.string.feature_auth_create_profile_username_doubled_separator_error,
        )
        UsernameError.SeparatorAtEnd -> UiText.Resource(
            Res.string.feature_auth_create_profile_username_separator_at_end_error,
        )
    }
}
