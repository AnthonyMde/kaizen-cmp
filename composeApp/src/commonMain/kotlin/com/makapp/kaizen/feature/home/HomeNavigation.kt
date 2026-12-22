package com.makapp.kaizen.feature.home

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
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
    onOpenFriends: () -> Unit,
    onCreateChallenge: () -> Unit,
    onOpenChallenge: (challengeId: String, isOwner: Boolean) -> Unit,
) {
    entry<HomeRoute.Home> {
        PlaceholderScreen(
            "Home",
            "Account" to onOpenAccount,
            "Friends" to onOpenFriends,
            "Create challenge" to onCreateChallenge,
            "My challenge" to { onOpenChallenge("1", true) },
            "A friend's challenge" to { onOpenChallenge("2", false) },
        )
    }
}
