package com.makapp.kaizen.feature.createchallenge.ui.edittext

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.createchallenge.ui.DiscardEditDialog
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.EditLayout
import com.makapp.kaizen.feature.createchallenge.ui.StepBackHandler
import com.makapp.kaizen.feature.createchallenge.ui.StepTextForm
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The motivation or the commitment of a challenge that exists: the two differ by their texts only. */
@Composable
internal fun EditTextScreen(
    challengeId: String,
    editedText: EditedText,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditTextViewModel = koinViewModel { parametersOf(challengeId, editedText) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            EditTextEvent.Saved -> onSaved()
            EditTextEvent.StepLeft -> onBack()
            is EditTextEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
        }
    }
    StepBackHandler(
        isEnabled = state.shouldHandleBack,
        onBack = { viewModel.onAction(EditTextAction.BackClicked) },
    )

    EditTextContent(
        state = state,
        textField = viewModel.textField,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}

@Composable
internal fun EditTextContent(
    state: EditTextUiState,
    textField: TextFieldState,
    onAction: (EditTextAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isDiscardDialogShown) {
        DiscardEditDialog(
            onConfirmClick = { onAction(EditTextAction.DiscardConfirmed) },
            onDismiss = { onAction(EditTextAction.DiscardDismissed) },
        )
    }
    EditLayout(
        title = state.title.asString(),
        status = state.status,
        notice = state.notice,
        isSubmitting = state.isSubmitting,
        onSaveClick = { onAction(EditTextAction.SaveClicked) },
        onBackClick = { onAction(EditTextAction.BackClicked) },
        modifier = modifier,
    ) {
        StepTextForm(
            info = state.info.asString(),
            placeholder = state.placeholder.asString(),
            field = textField,
            isEnabled = state.isFormEnabled,
        )
    }
}

@Preview
@Composable
private fun EditTextContentPreview() {
    PreviewTheme {
        EditTextContent(
            state = EditTextUiState(
                title = UiText.Raw("Commitment"),
                info = UiText.Raw("Kaizen is a 365-day adventure."),
                placeholder = UiText.Raw("I must read at least one page each day."),
                status = EditFormStatus.Editable,
                notice = null,
                isFormEnabled = true,
                isSubmitting = false,
                shouldHandleBack = false,
                isDiscardDialogShown = false,
            ),
            textField = TextFieldState("I read at least one page."),
            onAction = {},
        )
    }
}
