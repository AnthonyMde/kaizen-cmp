package com.makapp.kaizen.feature.auth.domain

import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    /**
     * Emits nothing until the session is known. Every change moves the whole app: `App()` resets
     * the stack to the screen of the new session, so no screen navigates on a sign-in, a sign-out
     * or a created profile.
     */
    val session: Flow<Session>
}
