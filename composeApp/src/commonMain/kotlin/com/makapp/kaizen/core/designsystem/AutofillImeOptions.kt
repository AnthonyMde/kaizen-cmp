package com.makapp.kaizen.core.designsystem

import androidx.compose.ui.text.input.PlatformImeOptions

// iOS reads the autofill type of a field here only: Compose ignores `semantics { contentType }`
// there. Android does the opposite, so a field sets both.

/** The email of an account: the plain email type offers a contact card, not the saved logins. */
internal expect val accountEmailImeOptions: PlatformImeOptions?

internal expect val newPasswordImeOptions: PlatformImeOptions?
