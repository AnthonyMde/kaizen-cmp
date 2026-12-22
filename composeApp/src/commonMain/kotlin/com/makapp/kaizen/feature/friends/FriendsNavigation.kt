package com.makapp.kaizen.feature.friends

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.navigation.Navigator
import com.makapp.kaizen.feature.friends.ui.FriendsScreen
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface FriendsRoute : NavKey {
    /** @property isSearchFocused opens with the keyboard up, ready to type a username. */
    @Serializable
    data class Friends(val isSearchFocused: Boolean = false) : FriendsRoute
}

@OptIn(ExperimentalSerializationApi::class)
val friendsNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<FriendsRoute>() }
}

fun EntryProviderScope<NavKey>.friendsEntries(navigator: Navigator) {
    entry<FriendsRoute.Friends> { route ->
        FriendsScreen(
            onBack = navigator::popBack,
            isSearchFocused = route.isSearchFocused,
        )
    }
}
