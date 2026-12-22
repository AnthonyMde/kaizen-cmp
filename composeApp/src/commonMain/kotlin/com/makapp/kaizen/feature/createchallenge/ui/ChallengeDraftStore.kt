package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** What the three steps of the creation edit together. Editing a challenge never uses it. */
internal class ChallengeDraftStore {
    /** `null` outside the flow, and in a step restored after a process death. */
    var draft: ChallengeDraft? = null
        private set

    // A new object each time, instead of emptied fields: the last step still shows the previous one
    // while it slides out.
    fun startDraft(): ChallengeDraft = ChallengeDraft().also { draft = it }

    fun clearDraft() {
        draft = null
    }
}

internal class ChallengeDraft {
    val nameField = TextFieldState()
    var maxLives by mutableIntStateOf(0)
    val motivationField = TextFieldState()
    val commitmentField = TextFieldState()

    val hasText: Boolean
        get() = listOf(nameField, motivationField, commitmentField).any { it.text.isNotBlank() }
}
