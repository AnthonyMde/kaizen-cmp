package com.makapp.kaizen.feature.createchallenge

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.makapp.kaizen.core.designsystem.component.PlaceholderScreen
import com.makapp.kaizen.core.navigation.Navigator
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
            PlaceholderScreen(
                "Infos",
                "Next" to { navigator.navigateTo(CreateChallengeRoute.Expectations()) },
                "Back" to { navigator.popBack() },
            )
        } else {
            PlaceholderScreen("Edit infos", "Back" to { navigator.popBack() })
        }
    }
    entry<CreateChallengeRoute.Expectations> { route ->
        if (route.editedChallengeId == null) {
            PlaceholderScreen(
                "Expectations",
                "Next" to { navigator.navigateTo(CreateChallengeRoute.Commitment()) },
                "Back" to { navigator.popBack() },
            )
        } else {
            PlaceholderScreen("Edit expectations", "Back" to { navigator.popBack() })
        }
    }
    entry<CreateChallengeRoute.Commitment> { route ->
        if (route.editedChallengeId == null) {
            PlaceholderScreen(
                "Commitment",
                "Create" to onChallengeCreated,
                "Back" to { navigator.popBack() },
            )
        } else {
            PlaceholderScreen("Edit commitment", "Back" to { navigator.popBack() })
        }
    }
}
