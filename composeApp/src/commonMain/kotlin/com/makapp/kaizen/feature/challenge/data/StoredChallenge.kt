package com.makapp.kaizen.feature.challenge.data

import com.makapp.kaizen.core.common.KResult
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import com.makapp.kaizen.feature.challenge.domain.ChallengeStatus
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** A challenge as the backend keeps it, with every rule as a pure function: no clock in here. */
internal data class StoredChallenge(
    val id: String,
    val ownerId: String,
    val name: String,
    val motivation: String?,
    val commitment: String?,
    val startDate: LocalDate,
    val maxLives: Int,
    val usedLives: Int = 0,
    /** The challenge day of the owner, which keeps moving once the challenge is paused or ended. */
    val today: LocalDate,
    val dayNumber: Int,
    val status: StoredStatus = StoredStatus.Ongoing,
    val isDoneToday: Boolean = false,
    val isPausePlanned: Boolean = false,
    val lastMissedDay: LocalDate? = null,
    val lastForgottenDay: LocalDate? = null,
    /** Set only once completed or failed. */
    val lastDay: LocalDate? = null,
    val isCompletionDismissed: Boolean = false,
) {
    private val yesterday: LocalDate get() = today.minus(1, DateTimeUnit.DAY)
    private val remainingLives: Int get() = maxLives - usedLives
    private val hasJustEnded: Boolean get() = lastDay != null && lastDay >= yesterday
    private val isOngoingOrPaused: Boolean
        get() = status == StoredStatus.Ongoing || status == StoredStatus.Paused

    private val forgetError: ChallengeError?
        get() = when {
            // First: a second tap would otherwise find the challenge changed by the first one.
            lastForgottenDay == yesterday -> ChallengeError.ForgetAlreadyUsed
            !isOngoingOrPaused && status != StoredStatus.Failed -> ChallengeError.WrongStatus
            lastMissedDay == null -> ChallengeError.NothingToForget
            lastMissedDay < yesterday -> ChallengeError.ForgetExpired
            else -> null
        }

    private val isArchived: Boolean
        get() = when (status) {
            StoredStatus.Ongoing, StoredStatus.Paused -> false
            StoredStatus.Failed -> !hasJustEnded
            StoredStatus.Completed -> isCompletionDismissed
            StoredStatus.GivenUp -> true
        }

    val isVisibleToFriends: Boolean
        get() = when (status) {
            StoredStatus.Ongoing, StoredStatus.Paused -> true
            StoredStatus.Failed, StoredStatus.Completed -> hasJustEnded
            StoredStatus.GivenUp -> false
        }

    fun toChallenge(timeZone: TimeZone, isOwner: Boolean): Challenge {
        val todayEndsAt = getChallengeDayEnd(today, timeZone)

        return Challenge(
            id = id,
            name = name,
            startDate = startDate,
            dayNumber = dayNumber,
            maxLives = maxLives,
            remainingLives = remainingLives,
            motivation = motivation,
            commitment = commitment,
            status = when (status) {
                StoredStatus.Ongoing -> ChallengeStatus.Ongoing(
                    today = today,
                    todayEndsAt = todayEndsAt,
                    isDoneToday = isDoneToday,
                    isPausePlanned = isPausePlanned,
                )
                StoredStatus.Paused -> ChallengeStatus.Paused
                StoredStatus.Failed -> ChallengeStatus.Failed
                StoredStatus.Completed -> ChallengeStatus.Completed
                StoredStatus.GivenUp -> ChallengeStatus.GivenUp
            },
            forgettableUntil = todayEndsAt.takeIf { isOwner && forgetError == null },
            isArchived = isOwner && isArchived,
        )
    }

    /** Closes one by one the days ended since the last call: each one missed costs its own life. */
    fun moveTo(newToday: LocalDate): StoredChallenge {
        var challenge = this
        while (challenge.today < newToday) {
            challenge = challenge.closeToday()
        }
        return challenge
    }

    private fun closeToday(): StoredChallenge {
        val tomorrow = today.plus(1, DateTimeUnit.DAY)
        val isMissed = !isDoneToday && today != startDate

        return when {
            status != StoredStatus.Ongoing -> copy(today = tomorrow)
            !isMissed -> copy(today = tomorrow).goToNextDay()
            remainingLives > 0 ->
                copy(today = tomorrow, usedLives = usedLives + 1, lastMissedDay = today).goToNextDay()
            // A planned pause is kept: forgetting this day must lead to it.
            else -> copy(
                today = tomorrow,
                status = StoredStatus.Failed,
                lastMissedDay = today,
                lastDay = today,
            )
        }
    }

    /** Yesterday counts: what the challenge becomes today. */
    private fun goToNextDay(): StoredChallenge = when {
        dayNumber == Challenge.LAST_DAY -> copy(status = StoredStatus.Completed, lastDay = yesterday)
        isPausePlanned -> copy(status = StoredStatus.Paused, isPausePlanned = false, lastDay = null)
        else -> copy(
            status = StoredStatus.Ongoing,
            dayNumber = dayNumber + 1,
            isDoneToday = false,
            lastDay = null,
        )
    }

    fun setDone(day: LocalDate, isDone: Boolean): KResult<StoredChallenge> = when {
        // Before the status: at 04:00 the challenge may also have paused or ended.
        day != today -> KResult.Failure(ChallengeError.DayClosed)
        status != StoredStatus.Ongoing -> KResult.Failure(ChallengeError.WrongStatus)
        isDone && dayNumber == Challenge.LAST_DAY ->
            KResult.Success(copy(isDoneToday = true, status = StoredStatus.Completed, lastDay = today))
        else -> KResult.Success(copy(isDoneToday = isDone))
    }

    fun updateNameAndLives(newName: String, newMaxLives: Int): KResult<StoredChallenge> {
        val error = when {
            !isOngoingOrPaused -> ChallengeError.WrongStatus
            newMaxLives < maxLives -> ChallengeError.InvalidLives
            else -> getNameErrorOrNull(newName) ?: getLivesErrorOrNull(newMaxLives)
        }

        return if (error == null) {
            KResult.Success(copy(name = newName.trim(), maxLives = newMaxLives))
        } else {
            KResult.Failure(error)
        }
    }

    fun updateMotivation(newMotivation: String?): KResult<StoredChallenge> =
        updateText(newMotivation) { copy(motivation = it) }

    fun updateCommitment(newCommitment: String?): KResult<StoredChallenge> =
        updateText(newCommitment) { copy(commitment = it) }

    private fun updateText(
        newText: String?,
        update: (String?) -> StoredChallenge,
    ): KResult<StoredChallenge> {
        val error = if (isOngoingOrPaused) getTextErrorOrNull(newText) else ChallengeError.WrongStatus

        return if (error == null) KResult.Success(update(newText.toStoredText())) else KResult.Failure(error)
    }

    fun planPause(day: LocalDate): KResult<StoredChallenge> =
        if (day == today) setPausePlanned(true) else KResult.Failure(ChallengeError.DayClosed)

    fun cancelPlannedPause(): KResult<StoredChallenge> = setPausePlanned(false)

    private fun setPausePlanned(isPlanned: Boolean): KResult<StoredChallenge> =
        changeIf(status == StoredStatus.Ongoing) { copy(isPausePlanned = isPlanned) }

    fun resume(): KResult<StoredChallenge> = changeIf(status == StoredStatus.Paused) {
        copy(status = StoredStatus.Ongoing, dayNumber = dayNumber + 1, isDoneToday = false)
    }

    fun giveUp(): KResult<StoredChallenge> =
        changeIf(isOngoingOrPaused) { copy(status = StoredStatus.GivenUp) }

    fun dismissCompletion(): KResult<StoredChallenge> =
        changeIf(status == StoredStatus.Completed) { copy(isCompletionDismissed = true) }

    fun forgetMissedDay(): KResult<StoredChallenge> {
        val error = forgetError
        if (error != null) return KResult.Failure(error)

        val challenge = copy(lastMissedDay = null, lastForgottenDay = yesterday)

        return KResult.Success(
            // The failing day used no life, and the challenge stopped there: it moves on now.
            if (status == StoredStatus.Failed) {
                challenge.goToNextDay()
            } else {
                challenge.copy(usedLives = usedLives - 1)
            },
        )
    }

    private fun changeIf(
        isAllowed: Boolean,
        change: () -> StoredChallenge,
    ): KResult<StoredChallenge> =
        if (isAllowed) KResult.Success(change()) else KResult.Failure(ChallengeError.WrongStatus)
}

internal enum class StoredStatus { Ongoing, Paused, Failed, Completed, GivenUp }

internal fun getNameErrorOrNull(name: String): ChallengeError? =
    ChallengeError.InvalidName.takeUnless { name.trim().length in 1..Challenge.MAX_NAME_LENGTH }

internal fun getLivesErrorOrNull(maxLives: Int): ChallengeError? =
    ChallengeError.InvalidLives.takeUnless { maxLives in 0..Challenge.MAX_LIVES }

internal fun getTextErrorOrNull(text: String?): ChallengeError? =
    ChallengeError.TextTooLong.takeIf { text.orEmpty().trim().length > Challenge.MAX_TEXT_LENGTH }

/** Blank means none. */
internal fun String?.toStoredText(): String? = this?.trim()?.ifEmpty { null }
