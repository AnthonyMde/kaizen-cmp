package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.LimitedTextField
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.feature.challenge.domain.Challenge
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_name_label
import kaizen.composeapp.generated.resources.feature_createchallenge_infos_name_placeholder
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun InfosForm(
    nameField: TextFieldState,
    nameError: UiText?,
    lives: LivesState,
    onLivesAction: (LivesAction) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LimitedTextField(
            state = nameField,
            maxLength = Challenge.MAX_NAME_LENGTH,
            label = stringResource(Res.string.feature_createchallenge_infos_name_label),
            placeholder = stringResource(Res.string.feature_createchallenge_infos_name_placeholder),
            error = nameError?.asString(),
            isEnabled = isEnabled,
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
        )
        LivesSection(
            state = lives,
            onAction = onLivesAction,
            isEnabled = isEnabled,
        )
    }
}

@Preview
@Composable
private fun InfosFormPreview() {
    PreviewTheme {
        InfosForm(
            nameField = TextFieldState("Reading"),
            nameError = null,
            lives = LivesState(areCardsShown = true, stepper = null),
            onLivesAction = {},
        )
    }
}
