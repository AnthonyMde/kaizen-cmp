package com.makapp.kaizen.app

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

internal class AppViewModel(
    sessionRepository: SessionRepository,
    uiStateConverter: AppUiStateConverter,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = sessionRepository.session
        .map(uiStateConverter::toUiState)
        .stateInWhileSubscribed(viewModelScope, initialValue = AppUiState(root = null))
}

// region UiState

@Immutable
internal data class AppUiState(val root: NavKey?)

// endregion
