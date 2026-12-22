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
 * Nothing is lost before [isFormFilled]. Past it, a profile still unknown, as for a form restored
 * after a process death, leaves nothing to compare with: what was typed may differ.
 */
internal fun hasUnsavedChanges(
    profile: Profile?,
    isFormFilled: Boolean,
    displayName: String,
    pickedAvatarIndex: Int?,
): Boolean {
    if (!isFormFilled) return false
    if (profile == null) return true

    val isDisplayNameChanged = displayName != profile.displayName.orEmpty()
    val isAvatarChanged = pickedAvatarIndex != null && pickedAvatarIndex != profile.avatarIndex

    return isDisplayNameChanged || isAvatarChanged
}
