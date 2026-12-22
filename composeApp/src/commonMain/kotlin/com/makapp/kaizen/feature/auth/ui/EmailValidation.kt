package com.makapp.kaizen.feature.auth.ui

import com.makapp.kaizen.core.designsystem.UiText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_auth_email_empty_error
import kaizen.composeapp.generated.resources.feature_auth_email_malformed_error

// Only what is surely a typing mistake: whether the address exists is the backend's business.
private val EmailRegex = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")

internal enum class EmailError { Empty, Malformed }

internal fun getEmailErrorOrNull(email: String): EmailError? = when {
    email.isEmpty() -> EmailError.Empty
    !EmailRegex.matches(email) -> EmailError.Malformed
    else -> null
}

internal fun EmailError.toUiText(): UiText = when (this) {
    EmailError.Empty -> UiText.Resource(Res.string.feature_auth_email_empty_error)
    EmailError.Malformed -> UiText.Resource(Res.string.feature_auth_email_malformed_error)
}
