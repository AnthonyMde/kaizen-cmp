package com.makapp.kaizen.feature.createchallenge.ui.motivation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import com.makapp.kaizen.feature.createchallenge.ui.ChallengeDraftStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

internal class MotivationViewModel(challengeDraftStore: ChallengeDraftStore) : ViewModel() {

    private val draft = challengeDraftStore.draft
    val motivationField = draft?.motivationField ?: TextFieldState()

    private val _events = Channel<MotivationEvent>(Channel.BUFFERED)
    val events: Flow<MotivationEvent> = _events.receiveAsFlow()

    init {
        if (draft == null) _events.trySend(MotivationEvent.DraftLost)
    }
}

// region Action, Event

internal sealed interface MotivationAction {
    data object NextClicked : MotivationAction
    data object BackClicked : MotivationAction
}

internal sealed interface MotivationEvent {
    /** The app was killed in the background: the first step has to be filled again. */
    data object DraftLost : MotivationEvent
}

// endregion
