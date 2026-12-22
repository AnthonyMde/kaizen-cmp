package com.makapp.kaizen.core.designsystem

import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_challenge_time_left
import kaizen.composeapp.generated.resources.core_designsystem_challenge_undo_failure_last_day_message
import kaizen.composeapp.generated.resources.core_designsystem_challenge_undo_failure_message
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlinx.collections.immutable.persistentListOf

/** The deadline of today shows from the evening: 20:00 for a day that ends at 04:00. */
private val DeadlineShownWithin = 8.hours

/** "h" and "min" read the same in the three languages of the app. A line never breaks before them. */
fun getTimeLeftText(timeLeft: Duration): String =
    if (timeLeft >= 1.hours) {
        "${timeLeft.inWholeHours}\u00A0h"
    } else {
        "${timeLeft.inWholeMinutes.coerceAtLeast(1)}\u00A0min"
    }

/** For a day not checked yet: `null` as long as it is too early to be useful. */
fun getDeadlineText(timeLeft: Duration): UiText? =
    if (timeLeft <= DeadlineShownWithin) {
        UiText.Resource(
            res = Res.string.core_designsystem_challenge_time_left,
            args = persistentListOf(getTimeLeftText(timeLeft)),
        )
    } else {
        null
    }

/** @param timeLeft before today ends, since a challenge saved from its failure may go on today. */
fun getUndoFailureMessage(isLastDay: Boolean, timeLeft: Duration): UiText =
    // Forgetting the last day completes the challenge: no kaizen is left for today.
    if (isLastDay) {
        UiText.Resource(Res.string.core_designsystem_challenge_undo_failure_last_day_message)
    } else {
        UiText.Resource(
            res = Res.string.core_designsystem_challenge_undo_failure_message,
            args = persistentListOf(getTimeLeftText(timeLeft)),
        )
    }
