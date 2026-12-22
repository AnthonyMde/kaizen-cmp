package com.makapp.kaizen.feature.friends

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
import com.makapp.kaizen.core.navigation.Navigator
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface FriendsRoute : NavKey {
    @Serializable
    data object Friends : FriendsRoute
}

@OptIn(ExperimentalSerializationApi::class)
val friendsNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<FriendsRoute>() }
}

fun EntryProviderScope<NavKey>.friendsEntries(navigator: Navigator) {
    entry<FriendsRoute.Friends> {
        PlaceholderScreen("Friends", "Back" to { navigator.popBack() })
    }
}
