package com.makapp.kaizen.feature.createchallenge.ui.infos

import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.createchallenge.ui.getLivesState
import com.makapp.kaizen.feature.createchallenge.ui.isNameMissing
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_name_empty_error

internal class InfosUiStateConverter {

    fun toUiState(
        viewModelState: InfosViewModelState,
        name: String,
        maxLives: Int,
        hasDraftText: Boolean,
    ) = InfosUiState(
        nameError = if (viewModelState.isNameErrorShown && isNameMissing(name)) {
            UiText.Resource(Res.string.feature_createchallenge_infos_name_empty_error)
        } else {
            null
        },
        lives = getLivesState(maxLives = maxLives, minLives = 0),
        shouldConfirmLeaving = hasDraftText,
        isLeaveConfirmationShown = viewModelState.isLeaveConfirmationShown,
    )
}
