package com.makapp.kaizen.feature.account

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
import com.makapp.kaizen.core.navigation.Navigator
import com.makapp.kaizen.feature.account.ui.account.AccountScreen
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface AccountRoute : NavKey {
    @Serializable
    data object Account : AccountRoute

    @Serializable
    data object Profile : AccountRoute
}

@OptIn(ExperimentalSerializationApi::class)
val accountNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<AccountRoute>() }
}

fun EntryProviderScope<NavKey>.accountEntries(
    navigator: Navigator,
    onOpenFriends: () -> Unit,
    onOpenArchives: () -> Unit,
    onCreateChallenge: () -> Unit,
) {
    entry<AccountRoute.Account> {
        AccountScreen(
            onBack = navigator::popBack,
            onOpenProfile = { navigator.navigateTo(AccountRoute.Profile) },
            onOpenFriends = onOpenFriends,
            onOpenArchives = onOpenArchives,
            onCreateChallenge = onCreateChallenge,
        )
    }
    entry<AccountRoute.Profile> {
        PlaceholderScreen("Profile", "Back" to { navigator.popBack() })
    }
}
