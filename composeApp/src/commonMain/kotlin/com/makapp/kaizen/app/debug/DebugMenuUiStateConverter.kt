package com.makapp.kaizen.app.debug

import com.makapp.kaizen.core.fakebackend.FakeBackendConditions
import com.makapp.kaizen.feature.auth.domain.Session

internal class DebugMenuUiStateConverter {

    fun toUiState(
        viewModelState: DebugMenuViewModelState,
        session: Session,
        conditions: FakeBackendConditions,
    ): DebugMenuUiState = DebugMenuUiState(
        isOpen = viewModelState.isOpen,
        settings = DebugMenuSettingsState(
            session = session,
            isOffline = conditions.isOffline,
            hasServerError = conditions.hasServerError,
            hasEmptyLists = conditions.hasEmptyLists,
            latency = conditions.latency,
        ),
    )
}
