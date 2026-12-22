package com.makapp.kaizen.feature.createchallenge.ui.commitment

import com.makapp.kaizen.core.common.KError
import com.makapp.kaizen.core.designsystem.toUiText

internal class CommitmentUiStateConverter {

    fun toUiState(viewModelState: CommitmentViewModelState) = CommitmentUiState(
        isSubmitting = viewModelState.isSubmitting,
    )

    fun toErrorEvent(error: KError): CommitmentEvent = CommitmentEvent.ShowError(error.toUiText())
}
