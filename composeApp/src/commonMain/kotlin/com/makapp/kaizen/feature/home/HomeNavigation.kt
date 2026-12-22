package com.makapp.kaizen.feature.home

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.feature.home.ui.HomeScreen
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface HomeRoute : NavKey {
    @Serializable
    data object Home : HomeRoute
}

@OptIn(ExperimentalSerializationApi::class)
val homeNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<HomeRoute>() }
}

fun EntryProviderScope<NavKey>.homeEntries(
    onOpenAccount: () -> Unit,
    onOpenFriends: (isSearchFocused: Boolean) -> Unit,
    onCreateChallenge: () -> Unit,
    onOpenChallenge: (challengeId: String, isOwner: Boolean) -> Unit,
) {
    entry<HomeRoute.Home> {
        HomeScreen(
            onOpenAccount = onOpenAccount,
            onOpenFriends = onOpenFriends,
            onCreateChallenge = onCreateChallenge,
            onOpenChallenge = onOpenChallenge,
        )
    }
}
