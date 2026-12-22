package com.makapp.kaizen.feature.challenge.domain

data class FriendChallenges(
    val friendId: String,
    /**
     * Only what a friend may see, ready to show: ongoing, paused, and completed or failed until the
     * end of the next day.
     */
    val challenges: List<Challenge>,
    /** Tells "no challenge any more" from "never had one" when [challenges] is empty. */
    val hasEndedChallenges: Boolean,
)
