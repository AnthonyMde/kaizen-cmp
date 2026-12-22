package com.makapp.kaizen.feature.friends.ui

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.friends.domain.Friend
import com.makapp.kaizen.feature.friends.domain.FriendsError
import com.makapp.kaizen.feature.friends.domain.SendRequestOutcome
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_friends_accept_error
import kaizen.composeapp.generated.resources.feature_friends_already_friends_error
import kaizen.composeapp.generated.resources.feature_friends_became_friends_message
import kaizen.composeapp.generated.resources.feature_friends_cancel_error
import kaizen.composeapp.generated.resources.feature_friends_decline_error
import kaizen.composeapp.generated.resources.feature_friends_favorite_description
import kaizen.composeapp.generated.resources.feature_friends_favorite_error
import kaizen.composeapp.generated.resources.feature_friends_not_friends_error
import kaizen.composeapp.generated.resources.feature_friends_remove_dialog_subtitle
import kaizen.composeapp.generated.resources.feature_friends_remove_error
import kaizen.composeapp.generated.resources.feature_friends_request_not_found_error
import kaizen.composeapp.generated.resources.feature_friends_request_sent_message
import kaizen.composeapp.generated.resources.feature_friends_request_waiting
import kaizen.composeapp.generated.resources.feature_friends_requests_title
import kaizen.composeapp.generated.resources.feature_friends_search_already_friends
import kaizen.composeapp.generated.resources.feature_friends_search_empty_error
import kaizen.composeapp.generated.resources.feature_friends_search_not_found_error
import kaizen.composeapp.generated.resources.feature_friends_search_own_account_error
import kaizen.composeapp.generated.resources.feature_friends_search_request_received
import kaizen.composeapp.generated.resources.feature_friends_search_request_sent
import kaizen.composeapp.generated.resources.feature_friends_send_error
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal class FriendsUiStateConverter {

    fun toUiState(
        viewModelState: FriendsViewModelState,
        typedUsername: String,
        friends: Observed<List<Friend>>,
        receivedRequests: Observed<List<Profile>>,
        sentRequests: Observed<List<Profile>>,
    ): FriendsUiState {
        val changes = viewModelState.changesInProgress
        val received = receivedRequests.value.orEmpty()
        val sent = sentRequests.value.orEmpty()
        val loadErrors = listOfNotNull(friends.error, receivedRequests.error, sentRequests.error)

        return FriendsUiState(
            isOffline = CommonError.NetworkUnreachable in loadErrors,
            loadError = loadErrors
                .firstOrNull { it != CommonError.NetworkUnreachable }
                ?.toUiText(),
            search = FriendSearchState(
                isButtonShown = typedUsername.isNotEmpty(),
                outcome = viewModelState.search
                    ?.takeIf { it.username == typedUsername }
                    ?.toOutcome(friends.value.orEmpty(), received, sent, changes),
            ),
            requests = getRequestsOrNull(received, sent, changes),
            friends = friends.toListState(changes),
            removal = viewModelState.removal?.toState(),
        )
    }

    fun toSearchErrorEvent(error: KError): FriendsEvent = FriendsEvent.ShowError(error.toUiText())

    fun toChangeErrorEvent(error: KError, change: FriendChange): FriendsEvent =
        FriendsEvent.ShowError(getChangeErrorText(error, change))

    fun toRequestSentEvent(outcome: SendRequestOutcome): FriendsEvent = FriendsEvent.ShowSuccess(
        UiText.Resource(
            when (outcome) {
                SendRequestOutcome.Sent -> Res.string.feature_friends_request_sent_message
                SendRequestOutcome.BecameFriends ->
                    Res.string.feature_friends_became_friends_message
            },
        ),
    )

    private fun FriendSearch.toOutcome(
        friends: List<Friend>,
        received: List<Profile>,
        sent: List<Profile>,
        changes: Map<String, FriendChange>,
    ): FriendSearchOutcome = when (this) {
        FriendSearch.EmptyUsername -> FriendSearchOutcome.Error(
            UiText.Resource(Res.string.feature_friends_search_empty_error),
        )
        is FriendSearch.InProgress -> FriendSearchOutcome.Searching
        is FriendSearch.Refused -> FriendSearchOutcome.Error(error.toUiText())
        is FriendSearch.Found -> {
            // From the lists on screen, never from the search: it would still say "request sent"
            // above the friend who has just accepted.
            val isFriend = friends.any { it.profile.id == profile.id }
            val isInvited = sent.any { it.id == profile.id }
            val hasInvitedMe = received.any { it.id == profile.id }
            val change = changes[profile.id]

            FriendSearchOutcome.Found(
                accountId = profile.id,
                name = profile.getShownName(),
                avatarIndex = profile.avatarIndex,
                relation = when {
                    isFriend -> UiText.Resource(Res.string.feature_friends_search_already_friends)
                    isInvited -> UiText.Resource(Res.string.feature_friends_search_request_sent)
                    hasInvitedMe ->
                        UiText.Resource(Res.string.feature_friends_search_request_received)
                    else -> null
                },
                button = when {
                    isFriend || isInvited -> null
                    hasInvitedMe -> FoundPersonButton.Accept(
                        isLoading = change == FriendChange.Accept,
                        isEnabled = change == null,
                    )
                    else -> FoundPersonButton.SendRequest(
                        isLoading = change == FriendChange.SendRequest,
                    )
                },
            )
        }
    }

    private fun getRequestsOrNull(
        received: List<Profile>,
        sent: List<Profile>,
        changes: Map<String, FriendChange>,
    ): FriendRequestsState? {
        val count = received.size + sent.size
        if (count == 0) return null

        return FriendRequestsState(
            title = UiText.Resource(
                res = Res.string.feature_friends_requests_title,
                args = persistentListOf(count),
            ),
            received = received
                .map { profile ->
                    ReceivedRequestRow(
                        accountId = profile.id,
                        name = profile.getShownName(),
                        avatarIndex = profile.avatarIndex,
                        answerInProgress = when (changes[profile.id]) {
                            FriendChange.Accept -> RequestAnswer.Accept
                            FriendChange.Decline -> RequestAnswer.Decline
                            else -> null
                        },
                    )
                }
                .toImmutableList(),
            sent = sent
                .map { profile ->
                    SentRequestRow(
                        accountId = profile.id,
                        label = UiText.Resource(
                            res = Res.string.feature_friends_request_waiting,
                            args = persistentListOf(profile.getShownName()),
                        ),
                        avatarIndex = profile.avatarIndex,
                        isCanceling = changes[profile.id] == FriendChange.CancelRequest,
                    )
                }
                .toImmutableList(),
            isDividerShown = received.isNotEmpty() && sent.isNotEmpty(),
        )
    }

    private fun Observed<List<Friend>>.toListState(
        changes: Map<String, FriendChange>,
    ): FriendListState {
        val friends = value.orEmpty()

        return when {
            friends.isNotEmpty() -> FriendListState.Loaded(
                rows = friends
                    .map { friend ->
                        val name = friend.profile.getShownName()

                        FriendRow(
                            accountId = friend.profile.id,
                            name = name,
                            avatarIndex = friend.profile.avatarIndex,
                            isFavorite = friend.isFavorite,
                            isFavoriteChanging =
                                changes[friend.profile.id] == FriendChange.SetFavorite,
                            favoriteDescription = UiText.Resource(
                                res = Res.string.feature_friends_favorite_description,
                                args = persistentListOf(name),
                            ),
                        )
                    }
                    .toImmutableList(),
            )
            error != null -> FriendListState.Unavailable
            value == null -> FriendListState.Loading
            else -> FriendListState.Empty
        }
    }

    private fun FriendRemoval.toState() = FriendRemovalState(
        subtitle = UiText.Resource(
            res = Res.string.feature_friends_remove_dialog_subtitle,
            args = persistentListOf(name),
        ),
        isRemoving = isRemoving,
        error = error?.let { getChangeErrorText(it, FriendChange.Remove) },
    )

    private fun getChangeErrorText(error: KError, change: FriendChange): UiText = when (error) {
        is FriendsError -> error.toUiText()
        CommonError.NetworkUnreachable -> error.toUiText()
        else -> UiText.Resource(
            when (change) {
                FriendChange.SendRequest -> Res.string.feature_friends_send_error
                FriendChange.Accept -> Res.string.feature_friends_accept_error
                FriendChange.Decline -> Res.string.feature_friends_decline_error
                FriendChange.CancelRequest -> Res.string.feature_friends_cancel_error
                FriendChange.SetFavorite -> Res.string.feature_friends_favorite_error
                FriendChange.Remove -> Res.string.feature_friends_remove_error
            },
        )
    }

    private fun FriendsError.toUiText(): UiText = UiText.Resource(
        when (this) {
            FriendsError.UserNotFound -> Res.string.feature_friends_search_not_found_error
            FriendsError.OwnAccount -> Res.string.feature_friends_search_own_account_error
            FriendsError.AlreadyFriends -> Res.string.feature_friends_already_friends_error
            FriendsError.RequestNotFound -> Res.string.feature_friends_request_not_found_error
            FriendsError.NotFriends -> Res.string.feature_friends_not_friends_error
        },
    )

    private fun Profile.getShownName(): String = displayName ?: username
}
