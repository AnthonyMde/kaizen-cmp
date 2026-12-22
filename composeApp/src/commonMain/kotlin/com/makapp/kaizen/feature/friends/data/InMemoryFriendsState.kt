package com.makapp.kaizen.feature.friends.data

import com.makapp.kaizen.feature.auth.domain.Profile

/** @property profiles every account that can be found, by id. */
internal data class InMemoryFriendsState(
    val profiles: Map<String, Profile>,
    val friends: List<StoredFriend>,
    val requests: List<StoredRequest>,
) {
    fun areFriends(accountId: String, otherId: String): Boolean =
        friends.any { it.ownerId == accountId && it.friendId == otherId }

    fun hasRequest(senderId: String, receiverId: String): Boolean =
        StoredRequest(senderId, receiverId) in requests

    fun withProfile(profile: Profile) = copy(profiles = profiles + (profile.id to profile))

    fun withRequest(senderId: String, receiverId: String) =
        if (hasRequest(senderId, receiverId)) {
            this
        } else {
            copy(requests = requests + StoredRequest(senderId, receiverId))
        }

    fun withoutRequest(senderId: String, receiverId: String) =
        copy(requests = requests - StoredRequest(senderId, receiverId))

    fun withFriendship(accountId: String, otherId: String) = this
        .withoutRequest(accountId, otherId)
        .withoutRequest(otherId, accountId)
        .copy(
            friends = friends +
                StoredFriend(ownerId = accountId, friendId = otherId, isFavorite = true) +
                StoredFriend(ownerId = otherId, friendId = accountId, isFavorite = true),
        )

    fun withoutFriendship(accountId: String, otherId: String) = copy(
        friends = friends.filterNot {
            (it.ownerId == accountId && it.friendId == otherId) ||
                (it.ownerId == otherId && it.friendId == accountId)
        },
    )

    fun withFavorite(accountId: String, friendId: String, isFavorite: Boolean) = copy(
        friends = friends.map {
            if (it.ownerId == accountId && it.friendId == friendId) {
                it.copy(isFavorite = isFavorite)
            } else {
                it
            }
        },
    )

    fun withoutAccount(accountId: String) = copy(
        profiles = profiles - accountId,
        friends = friends.filterNot { it.ownerId == accountId || it.friendId == accountId },
        requests = requests.filterNot { it.senderId == accountId || it.receiverId == accountId },
    )
}

/** One side of a friendship: the other side is stored too, with its own [isFavorite]. */
internal data class StoredFriend(
    val ownerId: String,
    val friendId: String,
    val isFavorite: Boolean,
)

internal data class StoredRequest(
    val senderId: String,
    val receiverId: String,
)
