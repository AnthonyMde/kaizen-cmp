package com.makapp.kaizen.feature.friends.data

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.core.fakebackend.FakeBackend
import com.makapp.kaizen.feature.auth.domain.Profile
import com.makapp.kaizen.feature.auth.domain.ProfileRepository
import com.makapp.kaizen.feature.auth.domain.Session
import com.makapp.kaizen.feature.auth.domain.SessionRepository
import com.makapp.kaizen.feature.friends.domain.Friend
import com.makapp.kaizen.feature.friends.domain.FriendsError
import com.makapp.kaizen.feature.friends.domain.FriendsRepository
import com.makapp.kaizen.feature.friends.domain.SendRequestOutcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
internal class InMemoryFriendsRepository(
    private val fakeBackend: FakeBackend,
    private val sessionRepository: SessionRepository,
    private val profileRepository: ProfileRepository,
) : FriendsRepository {

    private val state = MutableStateFlow(getSampleFriendsState())

    init {
        CoroutineScope(Dispatchers.Default).launch { followAccounts() }
    }

    override fun observeFriends(): Flow<KResult<List<Friend>>> = observe { accountId, state ->
        state.friends
            .filter { it.ownerId == accountId }
            .mapNotNull { friend ->
                state.profiles[friend.friendId]?.let { Friend(it, friend.isFavorite) }
            }
            .sortedBy { it.profile.getSortKey() }
    }

    override fun observeReceivedRequests(): Flow<KResult<List<Profile>>> =
        observe { accountId, state ->
            state.requests
                .filter { it.receiverId == accountId }
                .mapNotNull { state.profiles[it.senderId] }
                .sortedBy { it.getSortKey() }
        }

    override fun observeSentRequests(): Flow<KResult<List<Profile>>> = observe { accountId, state ->
        state.requests
            .filter { it.senderId == accountId }
            .mapNotNull { state.profiles[it.receiverId] }
            .sortedBy { it.getSortKey() }
    }

    override suspend fun findUser(username: String): KResult<Profile> = request { accountId ->
        val profile = state.value.profiles.values.find { it.username == username }

        when {
            profile == null -> KResult.Failure(FriendsError.UserNotFound)
            profile.id == accountId -> KResult.Failure(FriendsError.OwnAccount)
            else -> KResult.Success(profile)
        }
    }

    override suspend fun sendRequest(accountId: String): KResult<SendRequestOutcome> =
        request { myId ->
            val currentState = state.value

            when {
                accountId == myId -> KResult.Failure(FriendsError.OwnAccount)
                accountId !in currentState.profiles -> KResult.Failure(FriendsError.UserNotFound)
                currentState.areFriends(myId, accountId) ->
                    KResult.Failure(FriendsError.AlreadyFriends)
                currentState.hasRequest(senderId = accountId, receiverId = myId) -> {
                    state.update { it.withFriendship(myId, accountId) }
                    KResult.Success(SendRequestOutcome.BecameFriends)
                }
                else -> {
                    state.update { it.withRequest(senderId = myId, receiverId = accountId) }
                    KResult.Success(SendRequestOutcome.Sent)
                }
            }
        }

    override suspend fun cancelRequest(accountId: String): KResult<Unit> = request { myId ->
        changeRequest(senderId = myId, receiverId = accountId) {
            it.withoutRequest(senderId = myId, receiverId = accountId)
        }
    }

    override suspend fun acceptRequest(accountId: String): KResult<Unit> = request { myId ->
        changeRequest(senderId = accountId, receiverId = myId) {
            it.withFriendship(myId, accountId)
        }
    }

    override suspend fun declineRequest(accountId: String): KResult<Unit> = request { myId ->
        changeRequest(senderId = accountId, receiverId = myId) {
            it.withoutRequest(senderId = accountId, receiverId = myId)
        }
    }

    override suspend fun setFavorite(accountId: String, isFavorite: Boolean): KResult<Unit> =
        request { myId ->
            if (state.value.areFriends(myId, accountId)) {
                state.update { it.withFavorite(myId, accountId, isFavorite) }
                KResult.Success(Unit)
            } else {
                KResult.Failure(FriendsError.NotFriends)
            }
        }

    override suspend fun removeFriend(accountId: String): KResult<Unit> = request { myId ->
        state.update { it.withoutFriendship(myId, accountId) }
        KResult.Success(Unit)
    }

    /**
     * Nothing gives the profile of someone else: each account's own is kept when it signs in, so that
     * the next one to sign in finds it.
     */
    private suspend fun followAccounts() {
        var lastAccountId: String? = null

        sessionRepository.session.collectLatest { session ->
            val endedAccountId = lastAccountId
            lastAccountId = session.accountId

            if (session is Session.SignedOut && session.isAccountDeleted && endedAccountId != null) {
                state.update { it.withoutAccount(endedAccountId) }
            }
            if (session is Session.SignedIn) {
                profileRepository.observeProfile().collect { result ->
                    if (result is KResult.Success) state.update { it.withProfile(result.value) }
                }
            }
        }
    }

    private fun <T> observe(
        getAnswer: (accountId: String, state: InMemoryFriendsState) -> T,
    ): Flow<KResult<T>> = fakeBackend.observe(
        sessionRepository.session.flatMapLatest { session ->
            val accountId = session.accountId

            if (accountId == null) {
                flowOf(KResult.Failure(CommonError.SessionMissing))
            } else {
                state
                    .map { KResult.Success(getAnswer(accountId, it)) }
                    .distinctUntilChanged()
            }
        },
    )

    private suspend fun <T> request(answer: (myId: String) -> KResult<T>): KResult<T> =
        fakeBackend.request {
            val myId = sessionRepository.session.first().accountId

            if (myId == null) KResult.Failure(CommonError.SessionMissing) else answer(myId)
        }

    private fun changeRequest(
        senderId: String,
        receiverId: String,
        getChanged: (InMemoryFriendsState) -> InMemoryFriendsState,
    ): KResult<Unit> =
        if (state.value.hasRequest(senderId, receiverId)) {
            state.update(getChanged)
            KResult.Success(Unit)
        } else {
            KResult.Failure(FriendsError.RequestNotFound)
        }

    // Short of the contract: common Kotlin can't ignore accents, so a name starting with one comes last.
    private fun Profile.getSortKey(): String = (displayName ?: username).lowercase()
}
