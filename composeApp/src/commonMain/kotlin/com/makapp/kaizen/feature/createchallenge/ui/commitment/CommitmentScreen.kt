package com.makapp.kaizen.feature.createchallenge.ui.commitment

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.createchallenge.ui.StepBackHandler
import com.makapp.kaizen.feature.createchallenge.ui.StepLayout
import com.makapp.kaizen.feature.createchallenge.ui.StepTextForm
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_info
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_placeholder
import kaizen.composeapp.generated.resources.feature_createchallenge_commitment_title
import kaizen.composeapp.generated.resources.feature_createchallenge_create_button
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun CommitmentScreen(
    onChallengeCreated: () -> Unit,
    onBack: () -> Unit,
    onDraftLost: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CommitmentViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            CommitmentEvent.Created -> onChallengeCreated()
            CommitmentEvent.StepLeft -> onBack()
            CommitmentEvent.DraftLost -> onDraftLost()
            is CommitmentEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
        }
    }
    StepBackHandler(
        isEnabled = state.isSubmitting,
        onBack = { viewModel.onAction(CommitmentAction.BackClicked) },
    )

    CommitmentContent(
        state = state,
        commitmentField = viewModel.commitmentField,
        onAction = viewModel::onAction,
        modifier = modifier,
    )
}

@Composable
internal fun CommitmentContent(
    state: CommitmentUiState,
    commitmentField: TextFieldState,
    onAction: (CommitmentAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    StepLayout(
        title = stringResource(Res.string.feature_createchallenge_commitment_title),
        buttonLabel = stringResource(Res.string.feature_createchallenge_create_button),
        onButtonClick = { onAction(CommitmentAction.SubmitClicked) },
        onBackClick = { onAction(CommitmentAction.BackClicked) },
        modifier = modifier,
        isSubmitting = state.isSubmitting,
    ) {
        StepTextForm(
            info = stringResource(Res.string.feature_createchallenge_commitment_info),
            placeholder = stringResource(Res.string.feature_createchallenge_commitment_placeholder),
            field = commitmentField,
            isEnabled = !state.isSubmitting,
        )
    }
}

@Preview
@Composable
private fun CommitmentContentPreview() {
    PreviewTheme {
        CommitmentContent(
            state = CommitmentUiState(isSubmitting = false),
            commitmentField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun CommitmentContentSubmittingPreview() {
    PreviewTheme {
        CommitmentContent(
            state = CommitmentUiState(isSubmitting = true),
            commitmentField = TextFieldState("I read at least one page."),
            onAction = {},
        )
    }
}
