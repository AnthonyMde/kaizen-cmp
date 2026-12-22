package com.makapp.kaizen.feature.createchallenge.ui.editinfos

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
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.createchallenge.ui.DiscardEditDialog
import com.makapp.kaizen.feature.createchallenge.ui.EditFormStatus
import com.makapp.kaizen.feature.createchallenge.ui.EditLayout
import com.makapp.kaizen.feature.createchallenge.ui.InfosForm
import com.makapp.kaizen.feature.createchallenge.ui.LivesState
import com.makapp.kaizen.feature.createchallenge.ui.LivesStepperState
import com.makapp.kaizen.feature.createchallenge.ui.StepBackHandler
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_first_life_button
import kaizen.composeapp.generated.resources.feature_createchallenge_first_life_subtitle
import kaizen.composeapp.generated.resources.feature_createchallenge_first_life_title
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun EditInfosScreen(
    challengeId: String,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditInfosViewModel = koinViewModel { parametersOf(challengeId) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            EditInfosEvent.Saved -> onSaved()
            EditInfosEvent.StepLeft -> onBack()
            EditInfosEvent.FormRefused -> scope.launch { scrollState.animateScrollTo(0) }
            is EditInfosEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
        }
    }
    StepBackHandler(
        isEnabled = state.shouldHandleBack,
        onBack = { viewModel.onAction(EditInfosAction.BackClicked) },
    )

    EditInfosContent(
        state = state,
        nameField = viewModel.nameField,
        onAction = viewModel::onAction,
        modifier = modifier,
        scrollState = scrollState,
    )
}

@Composable
internal fun EditInfosContent(
    state: EditInfosUiState,
    nameField: TextFieldState,
    onAction: (EditInfosAction) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    if (state.isDiscardDialogShown) {
        DiscardEditDialog(
            onConfirmClick = { onAction(EditInfosAction.DiscardConfirmed) },
            onDismiss = { onAction(EditInfosAction.DiscardDismissed) },
        )
    }
    if (state.firstLifeConfirmation != null) {
        ConfirmationModal(
            title = stringResource(Res.string.feature_createchallenge_first_life_title),
            subtitle = stringResource(Res.string.feature_createchallenge_first_life_subtitle),
            confirmLabel = stringResource(Res.string.feature_createchallenge_first_life_button),
            onConfirmClick = { onAction(EditInfosAction.FirstLifeConfirmed) },
            onDismiss = { onAction(EditInfosAction.FirstLifeDismissed) },
            isLoading = state.isSubmitting,
            error = state.firstLifeConfirmation.error?.asString(),
        )
    }
    EditLayout(
        title = stringResource(Res.string.feature_createchallenge_infos_title),
        status = state.status,
        notice = state.notice,
        isSubmitting = state.isSubmitting,
        onSaveClick = { onAction(EditInfosAction.SaveClicked) },
        onBackClick = { onAction(EditInfosAction.BackClicked) },
        modifier = modifier,
        scrollState = scrollState,
    ) {
        InfosForm(
            nameField = nameField,
            nameError = state.nameError,
            lives = state.lives,
            onLivesAction = { onAction(EditInfosAction.LivesChanged(it)) },
            isEnabled = state.isFormEnabled,
        )
    }
}

@Preview
@Composable
private fun EditInfosContentTrueKaizenPreview() {
    PreviewTheme {
        EditInfosContent(
            state = EditInfosUiState(
                status = EditFormStatus.Editable,
                notice = null,
                nameError = null,
                lives = LivesState.TrueKaizen,
                isFormEnabled = true,
                isSubmitting = false,
                firstLifeConfirmation = null,
                shouldHandleBack = false,
                isDiscardDialogShown = false,
            ),
            nameField = TextFieldState("Reading"),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun EditInfosContentWithLivesPreview() {
    PreviewTheme {
        EditInfosContent(
            state = EditInfosUiState(
                status = EditFormStatus.Editable,
                notice = null,
                nameError = null,
                lives = LivesState.LivesToAdd(
                    stepper = LivesStepperState(
                        lives = 3,
                        canAdd = true,
                        canRemove = false,
                        info = UiText.Raw("You can only increase your number of lives (max. 12)."),
                    ),
                ),
                isFormEnabled = true,
                isSubmitting = false,
                firstLifeConfirmation = null,
                shouldHandleBack = false,
                isDiscardDialogShown = false,
            ),
            nameField = TextFieldState("Reading"),
            onAction = {},
        )
    }
}
