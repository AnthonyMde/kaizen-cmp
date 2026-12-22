package com.makapp.kaizen.feature.auth.ui.createprofile

import com.makapp.kaizen.feature.auth.domain.Profile

private val AllowedUsernameRegex = Regex("[a-z0-9._]*")
private val DoubledSeparatorRegex = Regex("[._]{2}")
private val Separators = setOf('.', '_')

internal enum class UsernameError {
    Empty,
    TooLong,
    ForbiddenCharacter,
    DoubledSeparator,
    SeparatorAtEnd,
}

internal data class CreateProfileFormErrors(
    val usernameError: UsernameError?,
    val isDisplayNameTooLong: Boolean,
) {
    val hasAny: Boolean
        get() = usernameError != null || isDisplayNameTooLong
}

internal fun getCreateProfileFormErrors(username: String, displayName: String) =
    CreateProfileFormErrors(
        usernameError = getUsernameErrorOrNull(username),
        isDisplayNameTooLong = displayName.length > Profile.MAX_DISPLAY_NAME_LENGTH,
    )

private fun getUsernameErrorOrNull(username: String): UsernameError? = when {
    username.isEmpty() -> UsernameError.Empty
    username.length > Profile.MAX_USERNAME_LENGTH -> UsernameError.TooLong
    !AllowedUsernameRegex.matches(username) -> UsernameError.ForbiddenCharacter
    DoubledSeparatorRegex.containsMatchIn(username) -> UsernameError.DoubledSeparator
    username.first() in Separators || username.last() in Separators -> UsernameError.SeparatorAtEnd
    else -> null
}
