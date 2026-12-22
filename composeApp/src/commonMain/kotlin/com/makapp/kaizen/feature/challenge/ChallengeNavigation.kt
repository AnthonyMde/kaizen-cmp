package com.makapp.kaizen.feature.challenge

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.navigation.Navigator
import com.makapp.kaizen.feature.challenge.ui.archives.ArchivesScreen
import com.makapp.kaizen.feature.challenge.ui.details.ChallengeDetailsScreen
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
        ChallengeDetailsScreen(
            challengeId = route.challengeId,
            isOwner = route.isOwner,
            onBack = navigator::popBack,
            onEditInfos = { onEditInfos(route.challengeId) },
            onEditMotivation = { onEditExpectations(route.challengeId) },
            onEditCommitment = { onEditCommitment(route.challengeId) },
        )
    }
    entry<ChallengeRoute.Archives> {
        ArchivesScreen(
            onOpenChallenge = { challengeId ->
                navigator.navigateTo(ChallengeRoute.Details(challengeId, isOwner = true))
            },
            onBack = navigator::popBack,
        )
    }
}
