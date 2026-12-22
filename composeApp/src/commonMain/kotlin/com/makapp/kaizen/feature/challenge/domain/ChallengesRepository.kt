package com.makapp.kaizen.feature.challenge.domain

import com.makapp.kaizen.core.common.KResult
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * The backend owns every rule: days, lives, ends and what can be forgotten. A screen shows what it
 * gets and recomputes nothing.
 *
 * When a day ends unchecked, a life is lost, or the challenge fails if none is left; the creation
 * day alone is free. A closed day never opens again, even if its owner changes time zone. What is
 * observed moves to the next day by itself.
 *
 * Any change can fail with [ChallengeError.NotFound], [ChallengeError.NotOwner], and
 * [ChallengeError.WrongStatus] when the status does not allow it, on top of what its own comment
 * says.
 */
interface ChallengesRepository {
    /**
     * The date to display. A change takes [ChallengeStatus.Ongoing.today] instead, which stays behind
     * while offline and ahead after a trip west.
     */
    fun observeToday(): Flow<LocalDate>

    /**
     * When the current day of the signed-in user ends, for a challenge that carries no deadline of its
     * own: a paused one has no [ChallengeStatus.Ongoing.todayEndsAt] to say how long resuming leaves.
     */
    fun observeTodayEndsAt(): Flow<Instant>

    /** Every challenge of the signed-in user, oldest first, archived ones included. */
    fun observeMyChallenges(): Flow<KResult<List<Challenge>>>

    /**
     * Mine, or one a friend lets me see: the same as in [observeFriendsChallenges]. Fails with
     * [ChallengeError.NotFound] once deleted, no longer visible, or no longer a friend's.
     */
    fun observeChallenge(id: String): Flow<KResult<Challenge>>

    /** In the order of [friendIds]. An id that is not a friend has no entry. */
    fun observeFriendsChallenges(friendIds: List<String>): Flow<KResult<List<FriendChallenges>>>

    /**
     * Today is its day 1. Blank texts count as none. Fails with [ChallengeError.InvalidName],
     * [ChallengeError.InvalidLives] or [ChallengeError.TextTooLong].
     */
    suspend fun createChallenge(
        name: String,
        maxLives: Int,
        motivation: String?,
        commitment: String?,
    ): KResult<Unit>

    /**
     * [day] is the [ChallengeStatus.Ongoing.today] the screen showed, so that a tap at 04:00 never
     * checks the wrong day: it fails with [ChallengeError.DayClosed].
     *
     * Checking [Challenge.LAST_DAY] completes the challenge at once and can't be undone: ask for a
     * confirmation before.
     */
    suspend fun setDone(id: String, day: LocalDate, isDone: Boolean): KResult<Unit>

    /**
     * Ongoing or paused only. The first life ends the true kaizen for good: ask for a confirmation
     * before. Fails with [ChallengeError.InvalidName] or [ChallengeError.InvalidLives].
     */
    suspend fun updateNameAndLives(id: String, name: String, maxLives: Int): KResult<Unit>

    /** Ongoing or paused only. Blank counts as none. Fails with [ChallengeError.TextTooLong]. */
    suspend fun updateMotivation(id: String, motivation: String?): KResult<Unit>

    /** Same rules as [updateMotivation]. */
    suspend fun updateCommitment(id: String, commitment: String?): KResult<Unit>

    /**
     * From the day after [day], which still counts. As in [setDone], [day] is the one the screen
     * showed: confirmed after 04:00, the pause would start a day later than announced. No effect on
     * the last day, which ends the challenge.
     */
    suspend fun planPause(id: String, day: LocalDate): KResult<Unit>

    suspend fun cancelPlannedPause(id: String): KResult<Unit>

    /** At once: today becomes the next day of the challenge, unchecked. */
    suspend fun resumeChallenge(id: String): KResult<Unit>

    /** Ongoing or paused only. Can't be undone. */
    suspend fun giveUpChallenge(id: String): KResult<Unit>

    /** Whatever its status. Can't be undone. */
    suspend fun deleteChallenge(id: String): KResult<Unit>

    /**
     * Counts yesterday as done: gives its life back, or revives the challenge it made fail. A revived
     * one is ongoing with today unchecked, paused if a pause was planned, or completed if yesterday
     * was the last day. Possible while [Challenge.forgettableUntil] is set; fails otherwise with
     * [ChallengeError.NothingToForget], [ChallengeError.ForgetExpired] or
     * [ChallengeError.ForgetAlreadyUsed].
     */
    suspend fun forgetMissedDay(id: String): KResult<Unit>

    /** Moves a completed challenge from home to the archives. */
    suspend fun dismissCompletion(id: String): KResult<Unit>
}
