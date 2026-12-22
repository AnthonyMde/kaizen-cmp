package com.makapp.kaizen.feature.createchallenge.ui

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.toUiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.challenge.domain.ChallengeError
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_ended_error
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_error
import kaizen.composeapp.generated.resources.feature_createchallenge_not_found_error
import kotlinx.collections.immutable.persistentListOf

/** What an edit can fail with. */
internal fun KError.toEditErrorText(): UiText = when (this) {
    ChallengeError.NotFound ->
        UiText.Resource(Res.string.feature_createchallenge_not_found_error)
    ChallengeError.WrongStatus -> UiText.Resource(Res.string.feature_createchallenge_ended_error)
    ChallengeError.InvalidLives -> UiText.Resource(
        res = Res.string.feature_createchallenge_lives_error,
        args = persistentListOf(Challenge.MAX_LIVES),
    )
    else -> toUiText()
}
