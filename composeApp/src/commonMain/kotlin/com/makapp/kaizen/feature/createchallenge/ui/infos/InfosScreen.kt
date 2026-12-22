package com.makapp.kaizen.feature.createchallenge.ui.infos

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.createchallenge.ui.InfosForm
import com.makapp.kaizen.feature.createchallenge.ui.LivesState
import com.makapp.kaizen.feature.createchallenge.ui.LivesStepperState
import com.makapp.kaizen.feature.createchallenge.ui.StepBackHandler
import com.makapp.kaizen.feature.createchallenge.ui.StepLayout
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_title
import kaizen.composeapp.generated.resources.feature_createchallenge_leave_button
import kaizen.composeapp.generated.resources.feature_createchallenge_leave_subtitle
import kaizen.composeapp.generated.resources.feature_createchallenge_leave_title
import kaizen.composeapp.generated.resources.feature_createchallenge_next_button
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun InfosScreen(
    onNext: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InfosViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            InfosEvent.FormAccepted -> onNext()
            InfosEvent.FormRefused -> scope.launch { scrollState.animateScrollTo(0) }
            InfosEvent.FlowLeft -> onLeave()
        }
    }
    StepBackHandler(
        isEnabled = state.shouldConfirmLeaving,
        onBack = { viewModel.onAction(InfosAction.BackClicked) },
    )

    InfosContent(
        state = state,
        nameField = viewModel.nameField,
        onAction = viewModel::onAction,
        modifier = modifier,
        scrollState = scrollState,
    )
}

@Composable
internal fun InfosContent(
    state: InfosUiState,
    nameField: TextFieldState,
    onAction: (InfosAction) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    if (state.isLeaveConfirmationShown) {
        ConfirmationModal(
            title = stringResource(Res.string.feature_createchallenge_leave_title),
            subtitle = stringResource(Res.string.feature_createchallenge_leave_subtitle),
            confirmLabel = stringResource(Res.string.feature_createchallenge_leave_button),
            onConfirmClick = { onAction(InfosAction.LeaveConfirmed) },
            onDismiss = { onAction(InfosAction.LeaveDismissed) },
        )
    }
    StepLayout(
        title = stringResource(Res.string.feature_createchallenge_infos_title),
        buttonLabel = stringResource(Res.string.feature_createchallenge_next_button),
        onButtonClick = { onAction(InfosAction.NextClicked) },
        onBackClick = { onAction(InfosAction.BackClicked) },
        modifier = modifier,
        scrollState = scrollState,
    ) {
        InfosForm(
            nameField = nameField,
            nameError = state.nameError,
            lives = state.lives,
            onLivesAction = { onAction(InfosAction.LivesChanged(it)) },
        )
    }
}

@Preview
@Composable
private fun InfosContentPreview() {
    PreviewTheme {
        InfosContent(
            state = InfosUiState(
                nameError = null,
                lives = LivesState(areCardsShown = true, stepper = null),
                shouldConfirmLeaving = false,
                isLeaveConfirmationShown = false,
            ),
            nameField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun InfosContentErrorPreview() {
    PreviewTheme {
        InfosContent(
            state = InfosUiState(
                nameError = UiText.Raw("You must give your kaizen a name."),
                lives = LivesState(
                    areCardsShown = true,
                    stepper = LivesStepperState(
                        lives = 2,
                        canAdd = true,
                        canRemove = true,
                        info = UiText.Raw("The number of days you can miss in the whole kaizen."),
                    ),
                ),
                shouldConfirmLeaving = false,
                isLeaveConfirmationShown = false,
            ),
            nameField = TextFieldState(),
            onAction = {},
        )
    }
}
