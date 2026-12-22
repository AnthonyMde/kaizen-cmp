package com.makapp.kaizen.feature.challenge

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
import com.makapp.kaizen.core.navigation.Navigator
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface ChallengeRoute : NavKey {
    @Serializable
    data class Details(val challengeId: String, val isOwner: Boolean) : ChallengeRoute

    @Serializable
    data object Archives : ChallengeRoute
}

@OptIn(ExperimentalSerializationApi::class)
val challengeNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<ChallengeRoute>() }
}

fun EntryProviderScope<NavKey>.challengeEntries(
    navigator: Navigator,
    onEditInfos: (challengeId: String) -> Unit,
    onEditExpectations: (challengeId: String) -> Unit,
    onEditCommitment: (challengeId: String) -> Unit,
) {
    entry<ChallengeRoute.Details> { route ->
        PlaceholderScreen(
            "Challenge ${route.challengeId}",
            "Edit infos" to { onEditInfos(route.challengeId) },
            "Edit expectations" to { onEditExpectations(route.challengeId) },
            "Edit commitment" to { onEditCommitment(route.challengeId) },
            "Back" to { navigator.popBack() },
        )
    }
    entry<ChallengeRoute.Archives> {
        PlaceholderScreen(
            "Archives",
            "Archived challenge" to {
                navigator.navigateTo(ChallengeRoute.Details(challengeId = "3", isOwner = true))
            },
            "Back" to { navigator.popBack() },
        )
    }
}
