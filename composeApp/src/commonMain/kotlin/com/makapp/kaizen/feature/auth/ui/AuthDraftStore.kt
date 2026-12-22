package com.makapp.kaizen.feature.auth.ui

import androidx.compose.foundation.text.input.TextFieldState

/**
 * The email typed on sign-in or sign-up. The two screens edit the same `TextFieldState`: a copy
 * each would have to be synchronized in both directions, back gesture included.
 */
internal class AuthDraftStore {
    val emailField = TextFieldState()
}
