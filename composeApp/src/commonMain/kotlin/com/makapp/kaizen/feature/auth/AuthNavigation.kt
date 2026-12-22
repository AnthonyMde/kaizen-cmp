package com.makapp.kaizen.feature.auth

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
import com.makapp.kaizen.core.navigation.Navigator
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface AuthRoute : NavKey {
    @Serializable
    data object SignIn : AuthRoute

    @Serializable
    data object CreateProfile : AuthRoute
}

@OptIn(ExperimentalSerializationApi::class)
val authNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<AuthRoute>() }
}

fun EntryProviderScope<NavKey>.authEntries(navigator: Navigator) {
    entry<AuthRoute.SignIn> {
        PlaceholderScreen("Sign in")
    }
    entry<AuthRoute.CreateProfile> {
        PlaceholderScreen("Create profile")
    }
}
