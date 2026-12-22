package com.makapp.kaizen.feature.friends.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.common.stateInWhileSubscribed
import com.makapp.kaizen.core.common.toObserved
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.friends.domain.FriendsError
import com.makapp.kaizen.feature.friends.domain.FriendsRepository
import com.makapp.kaizen.feature.friends.domain.SendRequestOutcome
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class FriendsViewModel(
    private val friendsRepository: FriendsRepository,
    private val uiStateConverter: FriendsUiStateConverter,
) : ViewModel() {

    val searchField = TextFieldState()

    private val typedUsername: String
        get() = searchField.text
            .trim()
            .toString()
            .removePrefix("@")
            .lowercase()

    private val viewModelState = MutableStateFlow(FriendsViewModelState())
    private var searchJob: Job? = null

    val uiState: StateFlow<FriendsUiState> = combine(
        viewModelState,
        snapshotFlow { typedUsername },
        friendsRepository.observeFriends().toObserved(),
        friendsRepository.observeReceivedRequests().toObserved(),
        friendsRepository.observeSentRequests().toObserved(),
        uiStateConverter::toUiState,
    ).stateInWhileSubscribed(
        scope = viewModelScope,
        initialValue = uiStateConverter.toUiState(
            viewModelState = viewModelState.value,
            typedUsername = typedUsername,
            friends = Observed(),
            receivedRequests = Observed(),
            sentRequests = Observed(),
        ),
    )

    private val _events = Channel<FriendsEvent>(Channel.BUFFERED)
    val events: Flow<FriendsEvent> = _events.receiveAsFlow()

    fun onAction(action: FriendsAction) {
        when (action) {
            FriendsAction.BackClicked -> Unit
            FriendsAction.SearchClicked -> search()
            is FriendsAction.SendRequestClicked -> sendRequest(action.accountId)
            is FriendsAction.AcceptClicked ->
                change(action.accountId, FriendChange.Accept) {
                    friendsRepository.acceptRequest(action.accountId)
                }
            is FriendsAction.DeclineClicked ->
                change(action.accountId, FriendChange.Decline) {
                    friendsRepository.declineRequest(action.accountId)
                }
            is FriendsAction.CancelRequestClicked ->
                change(action.accountId, FriendChange.CancelRequest) {
                    friendsRepository.cancelRequest(action.accountId)
                }
            is FriendsAction.FavoriteToggled ->
                change(action.accountId, FriendChange.SetFavorite) {
                    friendsRepository.setFavorite(action.accountId, action.isFavorite)
                }
            is FriendsAction.RemoveClicked -> viewModelState.update {
                it.copy(removal = FriendRemoval(action.accountId, action.name))
            }
            FriendsAction.RemoveConfirmed -> removeFriend()
            FriendsAction.RemoveDismissed -> closeRemoval()
        }
    }

    private fun search() {
        val username = typedUsername

        if (viewModelState.value.search == FriendSearch.InProgress(username)) return

        searchJob?.cancel()
        if (username.isEmpty()) {
            viewModelState.update { it.copy(search = FriendSearch.EmptyUsername) }
            return
        }

        viewModelState.update { it.copy(search = FriendSearch.InProgress(username)) }
        searchJob = viewModelScope.launch {
            when (val result = friendsRepository.findUser(username)) {
                is KResult.Success -> viewModelState.update {
                    it.copy(search = FriendSearch.Found(username, result.value))
                }
                is KResult.Failure -> showSearchFailure(result.error, username)
            }
        }
    }

    private suspend fun showSearchFailure(error: KError, username: String) {
        if (error is FriendsError) {
            viewModelState.update { it.copy(search = FriendSearch.Refused(username, error)) }
        } else {
            viewModelState.update { it.copy(search = null) }
            // Another username may have been typed since: nobody waits for this answer.
            if (typedUsername == username) {
                _events.send(uiStateConverter.toSearchErrorEvent(error))
            }
        }
    }

    private fun sendRequest(accountId: String) {
        val username = typedUsername

        change(accountId, FriendChange.SendRequest) {
            val result = friendsRepository.sendRequest(accountId)

            if (result is KResult.Success) showRequestSent(result.value, username)
            result
        }
    }

    private suspend fun showRequestSent(outcome: SendRequestOutcome, username: String) {
        // Never a username typed since.
        if (typedUsername == username) searchField.clearText()
        _events.send(uiStateConverter.toRequestSentEvent(outcome))
    }

    private fun change(
        accountId: String,
        change: FriendChange,
        request: suspend () -> KResult<Any>,
    ) {
        if (accountId in viewModelState.value.changesInProgress) return

        viewModelState.update {
            it.copy(changesInProgress = it.changesInProgress + (accountId to change))
        }
        viewModelScope.launch {
            val result = request()

            viewModelState.update { it.copy(changesInProgress = it.changesInProgress - accountId) }
            if (result is KResult.Failure) {
                _events.send(uiStateConverter.toChangeErrorEvent(result.error, change))
            }
        }
    }

    private fun closeRemoval() {
        // The answer to a request in progress would open the dialog again.
        if (viewModelState.value.removal?.isRemoving == true) return

        viewModelState.update { it.copy(removal = null) }
    }

    private fun removeFriend() {
        val removal = viewModelState.value.removal

        if (removal == null || removal.isRemoving) return

        viewModelState.update {
            it.copy(removal = removal.copy(isRemoving = true, error = null))
        }
        viewModelScope.launch {
            val nextRemoval = when (val result = friendsRepository.removeFriend(removal.accountId)) {
                is KResult.Success -> null
                is KResult.Failure -> removal.copy(error = result.error)
            }

            viewModelState.update { it.copy(removal = nextRemoval) }
        }
    }
}

internal data class FriendsViewModelState(
    val search: FriendSearch? = null,
    val changesInProgress: Map<String, FriendChange> = emptyMap(),
    val removal: FriendRemoval? = null,
)

/** Holds for its [username] only: typing another one hides it. */
internal sealed interface FriendSearch {
    val username: String

    data object EmptyUsername : FriendSearch {
        override val username = ""
    }

    data class InProgress(override val username: String) : FriendSearch
    data class Found(override val username: String, val profile: Profile) : FriendSearch
    data class Refused(override val username: String, val error: FriendsError) : FriendSearch
}

internal enum class FriendChange { SendRequest, Accept, Decline, CancelRequest, SetFavorite, Remove }

internal data class FriendRemoval(
    val accountId: String,
    val name: String,
    val isRemoving: Boolean = false,
    val error: KError? = null,
)

// region UiState, Action, Event

@Immutable
internal data class FriendsUiState(
    val isOffline: Boolean,
    val loadError: UiText?,
    val search: FriendSearchState,
    val requests: FriendRequestsState?,
    val friends: FriendListState,
    val removal: FriendRemovalState?,
)

@Immutable
internal data class FriendSearchState(
    val isButtonShown: Boolean,
    val outcome: FriendSearchOutcome?,
)

@Immutable
internal sealed interface FriendSearchOutcome {
    data object Searching : FriendSearchOutcome
    data class Error(val message: UiText) : FriendSearchOutcome
    data class Found(
        val accountId: String,
        val name: String,
        val avatarIndex: Int,
        val relation: UiText?,
        val button: FoundPersonButton?,
    ) : FriendSearchOutcome
}

@Immutable
internal sealed interface FoundPersonButton {
    data class SendRequest(val isLoading: Boolean) : FoundPersonButton
    data class Accept(val isLoading: Boolean, val isEnabled: Boolean) : FoundPersonButton
}

@Immutable
internal data class FriendRequestsState(
    val title: UiText,
    val received: ImmutableList<ReceivedRequestRow>,
    val sent: ImmutableList<SentRequestRow>,
    val isDividerShown: Boolean,
)

@Immutable
internal data class ReceivedRequestRow(
    val accountId: String,
    val name: String,
    val avatarIndex: Int,
    val answerInProgress: RequestAnswer?,
)

internal enum class RequestAnswer { Accept, Decline }

@Immutable
internal data class SentRequestRow(
    val accountId: String,
    val label: UiText,
    val avatarIndex: Int,
    val isCanceling: Boolean,
)

@Immutable
internal sealed interface FriendListState {
    data object Loading : FriendListState
    data object Unavailable : FriendListState
    data object Empty : FriendListState
    data class Loaded(val rows: ImmutableList<FriendRow>) : FriendListState
}

@Immutable
internal data class FriendRow(
    val accountId: String,
    val name: String,
    val avatarIndex: Int,
    val isFavorite: Boolean,
    val isFavoriteChanging: Boolean,
    val favoriteDescription: UiText,
)

@Immutable
internal data class FriendRemovalState(
    val subtitle: UiText,
    val isRemoving: Boolean,
    val error: UiText?,
)

internal sealed interface FriendsAction {
    data object BackClicked : FriendsAction
    data object SearchClicked : FriendsAction
    data class SendRequestClicked(val accountId: String) : FriendsAction
    data class AcceptClicked(val accountId: String) : FriendsAction
    data class DeclineClicked(val accountId: String) : FriendsAction
    data class CancelRequestClicked(val accountId: String) : FriendsAction
    data class FavoriteToggled(val accountId: String, val isFavorite: Boolean) : FriendsAction
    data class RemoveClicked(val accountId: String, val name: String) : FriendsAction
    data object RemoveConfirmed : FriendsAction
    data object RemoveDismissed : FriendsAction
}

internal sealed interface FriendsEvent {
    data class ShowError(val message: UiText) : FriendsEvent
    data class ShowSuccess(val message: UiText) : FriendsEvent
}

// endregion
