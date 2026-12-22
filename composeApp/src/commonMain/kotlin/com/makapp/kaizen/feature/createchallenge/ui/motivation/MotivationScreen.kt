package com.makapp.kaizen.feature.createchallenge.ui.motivation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.createchallenge.ui.StepLayout
import com.makapp.kaizen.feature.createchallenge.ui.StepTextForm
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_info
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_placeholder
import kaizen.composeapp.generated.resources.feature_createchallenge_motivation_title
import kaizen.composeapp.generated.resources.feature_createchallenge_next_button
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MotivationScreen(
    onNext: () -> Unit,
    onBack: () -> Unit,
    onDraftLost: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MotivationViewModel = koinViewModel(),
) {
    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            MotivationEvent.DraftLost -> onDraftLost()
        }
    }

    MotivationContent(
        motivationField = viewModel.motivationField,
        onAction = { action ->
            when (action) {
                MotivationAction.NextClicked -> onNext()
                MotivationAction.BackClicked -> onBack()
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun MotivationContent(
    motivationField: TextFieldState,
    onAction: (MotivationAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    StepLayout(
        title = stringResource(Res.string.feature_createchallenge_motivation_title),
        buttonLabel = stringResource(Res.string.feature_createchallenge_next_button),
        onButtonClick = { onAction(MotivationAction.NextClicked) },
        onBackClick = { onAction(MotivationAction.BackClicked) },
        modifier = modifier,
    ) {
        StepTextForm(
            info = stringResource(Res.string.feature_createchallenge_motivation_info),
            placeholder = stringResource(Res.string.feature_createchallenge_motivation_placeholder),
            field = motivationField,
        )
    }
}

@Preview
@Composable
private fun MotivationContentPreview() {
    PreviewTheme {
        MotivationContent(motivationField = TextFieldState(), onAction = {})
    }
}
