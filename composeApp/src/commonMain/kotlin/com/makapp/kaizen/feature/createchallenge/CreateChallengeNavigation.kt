package com.makapp.kaizen.feature.createchallenge

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.navigation.Navigator
import com.makapp.kaizen.feature.createchallenge.ui.commitment.CommitmentScreen
import com.makapp.kaizen.feature.createchallenge.ui.editinfos.EditInfosScreen
import com.makapp.kaizen.feature.createchallenge.ui.edittext.EditTextScreen
import com.makapp.kaizen.feature.createchallenge.ui.edittext.EditedText
import com.makapp.kaizen.feature.createchallenge.ui.infos.InfosScreen
import com.makapp.kaizen.feature.createchallenge.ui.motivation.MotivationScreen
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

@Serializable
sealed interface CreateChallengeRoute : NavKey {
    /** The three steps create a challenge, or edit [editedChallengeId] one step at a time. */
    val editedChallengeId: String?

    @Serializable
    data class Infos(override val editedChallengeId: String? = null) : CreateChallengeRoute

    @Serializable
    data class Expectations(override val editedChallengeId: String? = null) : CreateChallengeRoute

    @Serializable
    data class Commitment(override val editedChallengeId: String? = null) : CreateChallengeRoute
}

@OptIn(ExperimentalSerializationApi::class)
val createChallengeNavSerializers: SerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed<CreateChallengeRoute>() }
}

fun EntryProviderScope<NavKey>.createChallengeEntries(
    navigator: Navigator,
    onChallengeCreated: () -> Unit,
) {
    entry<CreateChallengeRoute.Infos> { route ->
        if (route.editedChallengeId == null) {
            InfosScreen(
                onNext = { navigator.navigateTo(CreateChallengeRoute.Expectations()) },
                onLeave = navigator::popBack,
            )
        } else {
            EditInfosScreen(
                challengeId = route.editedChallengeId,
                onSaved = navigator::popBack,
                onBack = navigator::popBack,
            )
        }
    }
    entry<CreateChallengeRoute.Expectations> { route ->
        if (route.editedChallengeId == null) {
            MotivationScreen(
                onNext = { navigator.navigateTo(CreateChallengeRoute.Commitment()) },
                onBack = navigator::popBack,
                onDraftLost = navigator::popBack,
            )
        } else {
            EditTextScreen(
                challengeId = route.editedChallengeId,
                editedText = EditedText.Motivation,
                onSaved = navigator::popBack,
                onBack = navigator::popBack,
            )
        }
    }
    entry<CreateChallengeRoute.Commitment> { route ->
        if (route.editedChallengeId == null) {
            CommitmentScreen(
                onChallengeCreated = onChallengeCreated,
                onBack = navigator::popBack,
                // One at a time, the motivation would flash on the way to the first step.
                onDraftLost = { repeat(2) { navigator.popBack() } },
            )
        } else {
            EditTextScreen(
                challengeId = route.editedChallengeId,
                editedText = EditedText.Commitment,
                onSaved = navigator::popBack,
                onBack = navigator::popBack,
            )
        }
    }
}
