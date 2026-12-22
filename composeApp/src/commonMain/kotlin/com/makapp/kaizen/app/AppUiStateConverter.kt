package com.makapp.kaizen.app

import com.makapp.kaizen.feature.auth.AuthRoute
import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.home.HomeRoute

internal class AppUiStateConverter {

    fun toUiState(session: Session): AppUiState = AppUiState(
        root = when (session) {
            Session.SignedOut -> AuthRoute.SignIn
            Session.SignedInWithoutProfile -> AuthRoute.CreateProfile
            Session.SignedIn -> HomeRoute.Home
        },
    )
}
