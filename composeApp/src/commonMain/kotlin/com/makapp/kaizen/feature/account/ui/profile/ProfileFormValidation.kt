package com.makapp.kaizen.feature.account.ui.profile

import com.makapp.kaizen.feature.auth.domain.Profile

internal data class ProfileFormErrors(val isDisplayNameTooLong: Boolean) {
    val hasAny: Boolean
        get() = isDisplayNameTooLong
}

internal fun getProfileFormErrors(displayName: String) = ProfileFormErrors(
    isDisplayNameTooLong = displayName.length > Profile.MAX_DISPLAY_NAME_LENGTH,
)

/**
 * Nothing to compare before [isFormFilled]: the empty field of a form not filled yet would count as a
 * removed display name.
 */
internal fun hasProfileChanges(
    profile: Profile?,
    isFormFilled: Boolean,
    displayName: String,
    pickedAvatarIndex: Int?,
): Boolean {
    if (profile == null || !isFormFilled) return false

    val isDisplayNameChanged = displayName != profile.displayName.orEmpty()
    val isAvatarChanged = pickedAvatarIndex != null && pickedAvatarIndex != profile.avatarIndex

    return isDisplayNameChanged || isAvatarChanged
}
