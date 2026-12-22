package com.makapp.kaizen.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.makapp.kaizen.core.navigation.BackStackNavigator
import com.makapp.kaizen.core.navigation.blockTouchesNavEntryDecorator
import com.makapp.kaizen.core.navigation.popTransitionSpec
import com.makapp.kaizen.core.navigation.predictivePopTransitionSpec
import com.makapp.kaizen.core.navigation.pushTransitionSpec
import com.makapp.kaizen.feature.account.AccountRoute
import com.makapp.kaizen.feature.account.accountEntries
import com.makapp.kaizen.feature.account.accountNavSerializers
import com.makapp.kaizen.feature.auth.authEntries
import com.makapp.kaizen.feature.auth.authNavSerializers
import com.makapp.kaizen.feature.challenge.ChallengeRoute
import com.makapp.kaizen.feature.challenge.challengeEntries
import com.makapp.kaizen.feature.challenge.challengeNavSerializers
import com.makapp.kaizen.feature.createchallenge.CreateChallengeRoute
import com.makapp.kaizen.feature.createchallenge.createChallengeEntries
import com.makapp.kaizen.feature.createchallenge.createChallengeNavSerializers
import com.makapp.kaizen.feature.friends.FriendsRoute
import com.makapp.kaizen.feature.friends.friendsEntries
import com.makapp.kaizen.feature.friends.friendsNavSerializers
import com.makapp.kaizen.feature.home.homeEntries
import com.makapp.kaizen.feature.home.homeNavSerializers
import kotlinx.serialization.modules.plus

internal val appNavConfig = SavedStateConfiguration {
    serializersModule = authNavSerializers +
        homeNavSerializers +
        challengeNavSerializers +
        createChallengeNavSerializers +
        friendsNavSerializers +
        accountNavSerializers
}

@Composable
internal fun AppNavDisplay(
    backStack: NavBackStack<NavKey>,
    navigator: BackStackNavigator,
    modifier: Modifier = Modifier,
) {
    val entries = remember(navigator) {
        entryProvider {
            authEntries(navigator)
            homeEntries(
                onOpenAccount = { navigator.navigateTo(AccountRoute.Account) },
                onOpenFriends = { isSearchFocused ->
                    navigator.navigateTo(FriendsRoute.Friends(isSearchFocused))
                },
                onCreateChallenge = { navigator.navigateTo(CreateChallengeRoute.Infos()) },
                onOpenChallenge = { challengeId, isOwner ->
                    navigator.navigateTo(ChallengeRoute.Details(challengeId, isOwner))
                },
            )
            challengeEntries(
                navigator = navigator,
                onEditInfos = { navigator.navigateTo(CreateChallengeRoute.Infos(it)) },
                onEditExpectations = { navigator.navigateTo(CreateChallengeRoute.Expectations(it)) },
                onEditCommitment = { navigator.navigateTo(CreateChallengeRoute.Commitment(it)) },
            )
            createChallengeEntries(
                navigator = navigator,
                onChallengeCreated = { navigator.popToRoot() },
            )
            friendsEntries(navigator)
            accountEntries(
                navigator = navigator,
                onOpenFriends = { navigator.navigateTo(FriendsRoute.Friends()) },
                onOpenArchives = { navigator.navigateTo(ChallengeRoute.Archives) },
                onCreateChallenge = { navigator.navigateTo(CreateChallengeRoute.Infos()) },
            )
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        // The default empties the stack when two system backs come in the same frame, and
        // `NavDisplay` throws on an empty one.
        onBack = navigator::popBack,
        // Setting the list replaces the default one: without the first, a screen forgets its scroll
        // position; without the second, `koinViewModel()` is shared by every screen of the app.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
            blockTouchesNavEntryDecorator,
        ),
        transitionSpec = pushTransitionSpec,
        popTransitionSpec = popTransitionSpec,
        predictivePopTransitionSpec = predictivePopTransitionSpec,
        entryProvider = entries,
    )
}
