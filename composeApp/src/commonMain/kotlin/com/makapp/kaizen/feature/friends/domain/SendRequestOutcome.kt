package com.makapp.kaizen.feature.friends.domain

enum class SendRequestOutcome {
    Sent,

    /** They had sent one too: it counts as accepted, see [FriendsRepository.acceptRequest]. */
    BecameFriends,
}
