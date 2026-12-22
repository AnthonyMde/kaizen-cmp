package com.makapp.kaizen.feature.auth.data

import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InMemorySessionRepository : SessionRepository {
    private val _session = MutableStateFlow<Session>(Session.SignedOut())
    override val session: StateFlow<Session> = _session.asStateFlow()

    /** For the debug menu only. */
    fun updateSession(session: Session) {
        _session.value = session
    }
}
