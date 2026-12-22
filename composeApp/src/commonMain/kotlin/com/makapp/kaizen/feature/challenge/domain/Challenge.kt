package com.makapp.kaizen.feature.challenge.domain

import kotlin.time.Instant
import kotlinx.datetime.LocalDate

data class Challenge(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    /** The last day counted: today while ongoing, frozen by a pause or an end. 1 to [LAST_DAY]. */
    val dayNumber: Int,
    /** How many days may be missed in the whole challenge. Can only be raised. */
    val maxLives: Int,
    val remainingLives: Int,
    val motivation: String?,
    val commitment: String?,
    val status: ChallengeStatus,
    /** Yesterday was missed, and its owner can undo it until then. Always `null` for a friend. */
    val forgettableUntil: Instant?,
    /** Its owner finds it in the archives when `true`, on home otherwise. Always `false` for a friend. */
    val isArchived: Boolean,
) {
    /** Lost for good at the first life added, even if it is never used. */
    val isTrueKaizen: Boolean get() = maxLives == 0

    companion object {
        const val LAST_DAY = 365
        const val MAX_LIVES = 12
        const val MAX_NAME_LENGTH = 20
        /** For the motivation and the commitment. */
        const val MAX_TEXT_LENGTH = 250
    }
}

sealed interface ChallengeStatus {
    data class Ongoing(
        /**
         * Not always the calendar date: a day starts at 04:00 in the owner's time zone, so at 01:00 on
         * Tuesday it is still Monday.
         */
        val today: LocalDate,
        val todayEndsAt: Instant,
        val isDoneToday: Boolean,
        /** The pause starts when today ends: today still counts. */
        val isPausePlanned: Boolean,
    ) : ChallengeStatus

    data object Paused : ChallengeStatus

    data object Failed : ChallengeStatus

    data object Completed : ChallengeStatus

    data object GivenUp : ChallengeStatus
}
