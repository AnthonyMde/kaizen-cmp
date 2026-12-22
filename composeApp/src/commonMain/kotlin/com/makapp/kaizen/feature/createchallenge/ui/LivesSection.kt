package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_createchallenge_kaizen_with_lives_text
import kaizen.composeapp.generated.resources.feature_createchallenge_kaizen_with_lives_title
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_add_description
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_label
import kaizen.composeapp.generated.resources.feature_createchallenge_lives_remove_description
import kaizen.composeapp.generated.resources.feature_createchallenge_true_kaizen_text
import kaizen.composeapp.generated.resources.feature_createchallenge_true_kaizen_title
import kaizen.composeapp.generated.resources.ic_add_circle_filled
import kaizen.composeapp.generated.resources.ic_minus_circle_filled
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Immutable
internal sealed interface LivesState {
    data object TrueKaizen : LivesState
    data class KaizenWithLives(val stepper: LivesStepperState) : LivesState

    /** The challenge already has lives: it can't be a true kaizen again, so there is no card. */
    data class LivesToAdd(val stepper: LivesStepperState) : LivesState
}

@Immutable
internal data class LivesStepperState(
    val lives: Int,
    val canAdd: Boolean,
    val canRemove: Boolean,
    val info: UiText,
)

@Composable
internal fun LivesSection(
    state: LivesState,
    onAction: (LivesAction) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    if (state is LivesState.LivesToAdd) {
        LivesStepper(
            state = state.stepper,
            onAction = onAction,
            isEnabled = isEnabled,
            modifier = modifier,
        )
    } else {
        // One call for the two choices: with one each, the cards would be replaced at each tap, and
        // the stepper would appear without its animation.
        KaizenCards(
            stepper = (state as? LivesState.KaizenWithLives)?.stepper,
            onAction = onAction,
            isEnabled = isEnabled,
            modifier = modifier,
        )
    }
}

/** @param stepper `null` while the true kaizen is the one chosen. */
@Composable
private fun KaizenCards(
    stepper: LivesStepperState?,
    onAction: (LivesAction) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KaizenCard(
            title = stringResource(Res.string.feature_createchallenge_true_kaizen_title),
            text = stringResource(Res.string.feature_createchallenge_true_kaizen_text),
            isSelected = stepper == null,
            isEnabled = isEnabled,
            onClick = { onAction(LivesAction.TrueKaizenClicked) },
        )
        KaizenCard(
            title = stringResource(Res.string.feature_createchallenge_kaizen_with_lives_title),
            text = stringResource(Res.string.feature_createchallenge_kaizen_with_lives_text),
            isSelected = stepper != null,
            isEnabled = isEnabled,
            onClick = { onAction(LivesAction.KaizenWithLivesClicked) },
        ) {
            if (stepper != null) {
                LivesStepper(
                    state = stepper,
                    onAction = onAction,
                    isEnabled = isEnabled,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun KaizenCard(
    title: String,
    text: String,
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = isSelected,
                        enabled = isEnabled,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    // No `maxLines`: a cut text would hide what the choice means.
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun LivesStepper(
    state: LivesStepperState,
    onAction: (LivesAction) -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val buttonColors = IconButtonDefaults.iconButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.feature_createchallenge_lives_label),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            IconButton(
                onClick = { onAction(LivesAction.RemoveClicked) },
                enabled = isEnabled && state.canRemove,
                colors = buttonColors,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_minus_circle_filled),
                    contentDescription = stringResource(
                        Res.string.feature_createchallenge_lives_remove_description,
                    ),
                    modifier = Modifier.size(32.dp),
                )
            }
            Text(
                text = state.lives.toString(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = { onAction(LivesAction.AddClicked) },
                enabled = isEnabled && state.canAdd,
                colors = buttonColors,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_add_circle_filled),
                    contentDescription = stringResource(
                        Res.string.feature_createchallenge_lives_add_description,
                    ),
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        // No `maxLines`: a cut rule would mislead.
        Text(
            text = state.info.asString(),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Preview
@Composable
private fun LivesSectionTrueKaizenPreview() {
    PreviewTheme {
        LivesSection(
            state = LivesState.TrueKaizen,
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun LivesSectionWithLivesPreview() {
    PreviewTheme {
        LivesSection(
            state = LivesState.KaizenWithLives(
                stepper = LivesStepperState(
                    lives = 1,
                    canAdd = true,
                    canRemove = false,
                    info = UiText.Raw("The number of days you can miss in the whole kaizen."),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun LivesSectionStepperOnlyPreview() {
    PreviewTheme {
        LivesSection(
            state = LivesState.LivesToAdd(
                stepper = LivesStepperState(
                    lives = 3,
                    canAdd = true,
                    canRemove = false,
                    info = UiText.Raw("You can only increase your number of lives (max. 12)."),
                ),
            ),
            onAction = {},
        )
    }
}
