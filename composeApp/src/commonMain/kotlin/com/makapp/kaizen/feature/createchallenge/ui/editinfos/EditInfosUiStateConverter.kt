package com.makapp.kaizen.feature.createchallenge.ui.editinfos

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.LeaveStep
import com.makapp.kaizen.feature.createchallenge.ui.getEditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.getEditNotice
import com.makapp.kaizen.feature.createchallenge.ui.getLivesState
import com.makapp.kaizen.feature.createchallenge.ui.hasUnsavedInfos
import com.makapp.kaizen.feature.createchallenge.ui.isNameMissing
import com.makapp.kaizen.feature.createchallenge.ui.shouldHandleBack
import com.makapp.kaizen.feature.createchallenge.ui.toEditErrorText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_name_empty_error

internal class EditInfosUiStateConverter {

    fun toUiState(
        viewModelState: EditInfosViewModelState,
        challenge: Observed<Challenge>,
        isFormFilled: Boolean,
        name: String,
        initialName: String,
        initialLives: Int,
        pickedLives: Int,
    ): EditInfosUiState {
        val status = getEditFormStatus(challenge, isFormFilled)

        return EditInfosUiState(
            status = status,
            notice = getEditNotice(challenge),
            nameError = if (viewModelState.isNameErrorShown && isNameMissing(name)) {
                UiText.Resource(Res.string.feature_createchallenge_infos_name_empty_error)
            } else {
                null
            },
            lives = getLivesState(maxLives = pickedLives, minLives = initialLives),
            isFormEnabled = status == EditFormStatus.Editable && !viewModelState.isSubmitting,
            isSubmitting = viewModelState.isSubmitting,
            firstLifeConfirmation = viewModelState.firstLifeConfirmation?.let {
                FirstLifeConfirmationState(error = it.error?.toEditErrorText())
            },
            shouldHandleBack = shouldHandleBack(
                isSubmitting = viewModelState.isSubmitting,
                leaveStep = viewModelState.leaveStep,
                hasChanges = hasUnsavedInfos(
                    status = status,
                    name = name,
                    initialName = initialName,
                    pickedLives = pickedLives,
                    initialLives = initialLives,
                ),
            ),
            isDiscardDialogShown = viewModelState.leaveStep == LeaveStep.ConfirmationAsked,
        )
    }

    fun toErrorEvent(error: KError): EditInfosEvent =
        EditInfosEvent.ShowError(error.toEditErrorText())
}
