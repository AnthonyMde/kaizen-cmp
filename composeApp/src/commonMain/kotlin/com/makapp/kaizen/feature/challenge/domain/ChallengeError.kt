package com.makapp.kaizen.feature.challenge.domain

import com.makapp.kaizen.core.common.KError

sealed interface ChallengeError : KError {
    /** Deleted, or not visible to this account: see [ChallengesRepository.observeChallenge]. */
    data object NotFound : ChallengeError
    data object NotOwner : ChallengeError

    /** The current status does not allow this change: it moved since the screen showed it. */
    data object WrongStatus : ChallengeError

    /** The day on screen ended before the change arrived. */
    data object DayClosed : ChallengeError

    /** Blank or too long. */
    data object InvalidName : ChallengeError

    /** Out of range, or fewer than the challenge already has. */
    data object InvalidLives : ChallengeError
    data object TextTooLong : ChallengeError

    data object NothingToForget : ChallengeError
    data object ForgetExpired : ChallengeError
    data object ForgetAlreadyUsed : ChallengeError
}
