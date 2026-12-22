package com.makapp.kaizen.feature.auth.domain

/**
 * What the others see of an account.
 *
 * @property id the account id.
 * @property username unique, lowercase and never changed: letters, digits, `.` and `_`, these two
 * neither doubled nor at either end.
 * @property displayName never blank. `null` when none was chosen: the username shows instead.
 * @property avatarIndex the position in the `avatars` of the design system.
 */
data class Profile(
    val id: String,
    val username: String,
    val displayName: String?,
    val avatarIndex: Int,
) {
    companion object {
        const val MAX_USERNAME_LENGTH = 30
        const val MAX_DISPLAY_NAME_LENGTH = 30
    }
}
