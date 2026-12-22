package com.makapp.kaizen.feature.createchallenge.ui

import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_new_info
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_raise_info
import kotlinx.collections.immutable.persistentListOf

internal sealed interface LivesAction {
    data object TrueKaizenClicked : LivesAction
    data object KaizenWithLivesClicked : LivesAction
    data object AddClicked : LivesAction
    data object RemoveClicked : LivesAction
}

/** @param minLives what the challenge already has: `0` for a new one or a true kaizen. */
internal fun getUpdatedMaxLives(maxLives: Int, minLives: Int, action: LivesAction): Int = when (action) {
    LivesAction.TrueKaizenClicked -> minLives
    // The card may be tapped again once chosen: the lives picked stay.
    LivesAction.KaizenWithLivesClicked -> maxLives.coerceAtLeast(1)
    LivesAction.AddClicked -> (maxLives + 1).coerceAtMost(Challenge.MAX_LIVES)
    LivesAction.RemoveClicked -> (maxLives - 1).coerceAtLeast(getLowestStep(minLives))
}

internal fun getLivesState(maxLives: Int, minLives: Int) = LivesState(
    areCardsShown = minLives == 0,
    stepper = if (maxLives == 0) {
        null
    } else {
        LivesStepperState(
            lives = maxLives,
            canAdd = maxLives < Challenge.MAX_LIVES,
            canRemove = maxLives > getLowestStep(minLives),
            info = UiText.Resource(
                res = if (minLives == 0) {
                    Res.string.feature_createchallenge_lives_new_info
                } else {
                    Res.string.feature_createchallenge_lives_raise_info
                },
                args = persistentListOf(Challenge.MAX_LIVES),
            ),
        )
    },
)

// Going down to 0 is a choice of its own, made on the true kaizen card.
private fun getLowestStep(minLives: Int): Int = minLives.coerceAtLeast(1)
