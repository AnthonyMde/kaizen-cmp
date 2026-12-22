package com.makapp.kaizen.feature.friends.domain

import com.makapp.kaizen.core.common.KError

sealed interface FriendsError : KError {
    /** Never existed, has no profile yet, or was deleted. */
    data object UserNotFound : FriendsError
    data object OwnAccount : FriendsError
    data object AlreadyFriends : FriendsError

    /** Accepted, declined or canceled since the screen showed it. */
    data object RequestNotFound : FriendsError
    data object NotFriends : FriendsError
}
