package com.makapp.kaizen.feature.createchallenge.ui.edittext

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.common.Observed
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.feature.challenge.domain.Challenge
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.LeaveStep
import com.makapp.kaizen.feature.createchallenge.ui.hasUnsavedText
import com.makapp.kaizen.feature.createchallenge.ui.shouldHandleBack
import com.makapp.kaizen.feature.createchallenge.ui.getEditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.getEditNotice
import com.makapp.kaizen.feature.createchallenge.ui.toEditErrorText
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_info
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_placeholder
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_title
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_info
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_placeholder
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_title

internal class EditTextUiStateConverter {

    fun toUiState(
        editedText: EditedText,
        viewModelState: EditTextViewModelState,
        challenge: Observed<Challenge>,
        isFormFilled: Boolean,
        text: String,
        initialText: String,
    ): EditTextUiState {
        val status = getEditFormStatus(challenge, isFormFilled)

        return EditTextUiState(
            title = UiText.Resource(
                when (editedText) {
                    EditedText.Motivation -> Res.string.feature_createchallenge_motivation_title
                    EditedText.Commitment -> Res.string.feature_createchallenge_commitment_title
                },
            ),
            info = UiText.Resource(
                when (editedText) {
                    EditedText.Motivation -> Res.string.feature_createchallenge_motivation_info
                    EditedText.Commitment -> Res.string.feature_createchallenge_commitment_info
                },
            ),
            placeholder = UiText.Resource(
                when (editedText) {
                    EditedText.Motivation -> Res.string.feature_createchallenge_motivation_placeholder
                    EditedText.Commitment -> Res.string.feature_createchallenge_commitment_placeholder
                },
            ),
            status = status,
            notice = getEditNotice(challenge),
            isFormEnabled = status == EditFormStatus.Editable && !viewModelState.isSubmitting,
            isSubmitting = viewModelState.isSubmitting,
            shouldHandleBack = shouldHandleBack(
                isSubmitting = viewModelState.isSubmitting,
                leaveStep = viewModelState.leaveStep,
                hasChanges = hasUnsavedText(status, text, initialText),
            ),
            isDiscardDialogShown = viewModelState.leaveStep == LeaveStep.ConfirmationAsked,
        )
    }

    fun toErrorEvent(error: KError): EditTextEvent = EditTextEvent.ShowError(error.toEditErrorText())
}
