package com.makapp.kaizen.feature.createchallenge.ui.editinfos

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.createchallenge.ui.getEditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.getLivesState
import com.makapp.kaizen.feature.createchallenge.ui.toEditErrorText
import com.makapp.kaizen.feature.createchallenge.ui.toEditNotice
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_name_empty_error

internal class EditInfosUiStateConverter {

    fun toUiState(
        viewModelState: EditInfosViewModelState,
        challenge: Observed<Challenge>,
        isFormFilled: Boolean,
        name: String,
        pickedLives: Int,
    ): EditInfosUiState {
        val minLives = challenge.value?.maxLives ?: 0

        return EditInfosUiState(
            status = getEditFormStatus(challenge, isFormFilled),
            notice = challenge.error?.toEditNotice(),
            nameError = if (viewModelState.isNameErrorShown && name.isBlank()) {
                UiText.Resource(Res.string.feature_createchallenge_infos_name_empty_error)
            } else {
                null
            },
            lives = getLivesState(
                maxLives = pickedLives.coerceAtLeast(minLives),
                minLives = minLives,
            ),
            isSubmitting = viewModelState.isSubmitting,
            firstLifeConfirmation = viewModelState.firstLifeConfirmation?.let {
                FirstLifeConfirmationState(error = it.error?.toEditErrorText())
            },
        )
    }

    fun toErrorEvent(error: KError): EditInfosEvent =
        EditInfosEvent.ShowError(error.toEditErrorText())
}
