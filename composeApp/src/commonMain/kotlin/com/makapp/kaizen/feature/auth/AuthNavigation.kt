package com.makapp.kaizen.feature.auth

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.navigation.Navigator
import com.makapp.kaizen.feature.auth.ui.createprofile.CreateProfileScreen
import com.makapp.kaizen.feature.auth.ui.signin.SignInScreen
import com.makapp.kaizen.feature.auth.ui.signup.SignUpScreen
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface AuthRoute : NavKey {
    @Serializable
    data object SignIn : AuthRoute

    @Serializable
    data object SignUp : AuthRoute

    @Serializable
    data object CreateProfile : AuthRoute
}

@OptIn(ExperimentalSerializationApi::class)
val authNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<AuthRoute>() }
}

fun EntryProviderScope<NavKey>.authEntries(navigator: Navigator) {
    entry<AuthRoute.SignIn> {
        SignInScreen(onOpenSignUp = { navigator.navigateTo(AuthRoute.SignUp) })
    }
    entry<AuthRoute.SignUp> {
        SignUpScreen(onBackToSignIn = navigator::popBack)
    }
    entry<AuthRoute.CreateProfile> {
        CreateProfileScreen()
    }
}
