package com.makapp.kaizen.feature.friends.domain

import com.makapp.kaizen.feature.auth.domain.Profile

/** @property isFavorite shown on home. Private: the friend never knows. */
data class Friend(
    val profile: Profile,
    val isFavorite: Boolean,
)
