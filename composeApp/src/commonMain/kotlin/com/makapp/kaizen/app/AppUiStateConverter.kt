package com.makapp.kaizen.app

import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.AuthRoute
import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.home.HomeRoute
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.app_account_deleted_message

internal class AppUiStateConverter {

    val accountDeletedMessage: UiText = UiText.Resource(Res.string.app_account_deleted_message)

    fun toUiState(session: Session): AppUiState = AppUiState(
        root = when (session) {
            is Session.SignedOut -> AuthRoute.SignIn
            is Session.SignedInWithoutProfile -> AuthRoute.CreateProfile
            is Session.SignedIn -> HomeRoute.Home
        },
    )
}
