package com.makapp.kaizen.feature.friends.domain

import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.feature.auth.domain.Profile
import kotlinx.coroutines.flow.Flow

/**
 * The friends and friend requests of the signed-in account. A friendship is always mutual, and two
 * accounts have at most one request between them: the other person's account id, their [Profile.id],
 * is enough to name either.
 *
 * What is observed follows every change, the other person's included. A failure does not end it: the
 * list comes back by itself once the cause is gone. Each list is complete, however long, and sorted by
 * the name shown, the username when there is no display name, ignoring case and accents. A deleted
 * account leaves every list.
 */
interface FriendsRepository {
    fun observeFriends(): Flow<KResult<List<Friend>>>

    /** Who waits for my answer. */
    fun observeReceivedRequests(): Flow<KResult<List<Profile>>>

    /** Whose answer I wait for. */
    fun observeSentRequests(): Flow<KResult<List<Profile>>>

    /**
     * The one account with exactly this [Profile.username], so in lowercase and without "@". Fails
     * with [FriendsError.UserNotFound] or [FriendsError.OwnAccount].
     */
    suspend fun findUser(username: String): KResult<Profile>

    /**
     * Allowed again after a decline, a cancel or a removal. Sending it twice changes nothing. Fails
     * with [FriendsError.UserNotFound], [FriendsError.OwnAccount] or [FriendsError.AlreadyFriends].
     */
    suspend fun sendRequest(accountId: String): KResult<SendRequestOutcome>

    /** Fails with [FriendsError.RequestNotFound]. */
    suspend fun cancelRequest(accountId: String): KResult<Unit>

    /** Each becomes a favorite of the other. Fails with [FriendsError.RequestNotFound]. */
    suspend fun acceptRequest(accountId: String): KResult<Unit>

    /** Nobody is told: the sender only stops seeing it. Fails with [FriendsError.RequestNotFound]. */
    suspend fun declineRequest(accountId: String): KResult<Unit>

    /** Fails with [FriendsError.NotFriends]. */
    suspend fun setFavorite(accountId: String, isFavorite: Boolean): KResult<Unit>

    /**
     * For both, and nobody is told: ask for a confirmation before. Succeeds when they are no longer
     * friends already.
     */
    suspend fun removeFriend(accountId: String): KResult<Unit>
}
