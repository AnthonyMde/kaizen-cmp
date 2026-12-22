package com.makapp.kaizen.feature.home.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.TrueKaizenMark
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_challenge_completed_message
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_button
import kaizen.composeapp.generated.resources.feature_home_archive_button
import kaizen.composeapp.generated.resources.feature_home_life_lost
import kaizen.composeapp.generated.resources.feature_home_mine_empty_subtitle
import kaizen.composeapp.generated.resources.feature_home_mine_empty_title
import kaizen.composeapp.generated.resources.feature_home_mine_ended_subtitle
import kaizen.composeapp.generated.resources.feature_home_mine_ended_title
import kaizen.composeapp.generated.resources.feature_home_mine_title
import kaizen.composeapp.generated.resources.feature_home_mine_unavailable
import kaizen.composeapp.generated.resources.feature_home_paused
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.myChallengeItems(
    state: MyChallengesState,
    onAction: (HomeAction) -> Unit,
) {
    item(key = "mine-title") { MyChallengesTitle(modifier = Modifier.animateItem()) }
    if (state.loadError != null) {
        item(key = "mine-load-error") {
            FormErrorText(
                message = state.loadError.asString(),
                modifier = Modifier.animateItem(),
                textAlign = TextAlign.Center,
            )
        }
    }
    when (state.content) {
        MyChallengesContentState.Loading -> items(count = 2, key = { "mine-loading-$it" }) {
            HomeRowPlaceholder()
        }
        MyChallengesContentState.Unavailable -> item(key = "mine-unavailable") {
            HomeMessage(text = stringResource(Res.string.feature_home_mine_unavailable))
        }
        MyChallengesContentState.NeverStarted -> item(key = "mine-never-started") {
            EmptyChallenges(
                title = stringResource(Res.string.feature_home_mine_empty_title),
                subtitle = stringResource(Res.string.feature_home_mine_empty_subtitle),
                modifier = Modifier
                    .clip(HomeRowShape)
                    .clickable(role = Role.Button) { onAction(HomeAction.CreateChallengeClicked) },
            )
        }
        MyChallengesContentState.AllEnded -> item(key = "mine-all-ended") {
            EmptyChallenges(
                title = stringResource(Res.string.feature_home_mine_ended_title),
                subtitle = stringResource(Res.string.feature_home_mine_ended_subtitle),
            )
        }
        is MyChallengesContentState.Loaded -> items(
            items = state.content.rows,
            key = { "mine-${it.id}" },
        ) { row ->
            val modifier = Modifier.animateItem()

            when (row) {
                is MyChallengeState.Ongoing -> OngoingRow(row, onAction, modifier)
                is MyChallengeState.Paused -> PausedRow(row, onAction, modifier)
                is MyChallengeState.Completed -> CompletedCard(row, onAction, modifier)
                is MyChallengeState.Failed -> FailedCard(row, onAction, modifier)
            }
        }
    }
}

@Composable
private fun MyChallengesTitle(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.feature_home_mine_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
        )
        HorizontalDivider(
            modifier = Modifier.width(120.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun EmptyChallenges(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, HomeRowShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = subtitle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun OngoingRow(
    state: MyChallengeState.Ongoing,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        if (state.isDone) colorScheme.tertiaryContainer else colorScheme.secondaryContainer,
    )
    val contentColor =
        if (state.isDone) colorScheme.onTertiaryContainer else colorScheme.onSecondaryContainer

    ChallengeBox(
        color = containerColor,
        onClick = { onAction(HomeAction.MyChallengeClicked(state.id)) },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = HomeRowMinHeight)
                .padding(start = 8.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = state.isDone,
                onCheckedChange = { isDone ->
                    onAction(
                        HomeAction.DoneToggled(
                            challengeId = state.id,
                            day = state.today,
                            isDone = isDone,
                            isLastDay = state.isLastDay,
                        ),
                    )
                },
                modifier = Modifier.semantics { contentDescription = state.name },
                colors = CheckboxDefaults.colors(checkedColor = colorScheme.tertiary),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                ChallengeName(
                    name = state.name,
                    isTrueKaizen = state.isTrueKaizen,
                    color = contentColor,
                )
                if (state.timeLeft != null) ChallengeNote(state.timeLeft, contentColor)
                if (state.pauseNotice != null) ChallengeNote(state.pauseNotice, contentColor)
            }
            ChallengeDay(
                label = state.dayLabel,
                color = if (state.isDone) colorScheme.tertiary else colorScheme.secondary,
            )
        }
        if (state.lostLife != null) {
            LostLifeSection(
                challengeId = state.id,
                state = state.lostLife,
                color = contentColor,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun PausedRow(
    state: MyChallengeState.Paused,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant

    ChallengeBox(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        onClick = { onAction(HomeAction.MyChallengeClicked(state.id)) },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = HomeRowMinHeight)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                ChallengeName(
                    name = state.name,
                    isTrueKaizen = state.isTrueKaizen,
                    color = contentColor,
                )
                ChallengeNote(UiText.Resource(Res.string.feature_home_paused), contentColor)
            }
            ChallengeDay(label = state.dayLabel, color = contentColor)
        }
        if (state.lostLife != null) {
            LostLifeSection(
                challengeId = state.id,
                state = state.lostLife,
                color = contentColor,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun LostLifeSection(
    challengeId: String,
    state: LostLifeState,
    color: Color,
    onAction: (HomeAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // No `maxLines`: it says what the button does.
        Text(
            text = stringResource(Res.string.feature_home_life_lost),
            color = color,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        ForgetButton(
            onClick = { onAction(HomeAction.ForgetClicked(challengeId)) },
            isLoading = state.isForgetting,
        )
    }
}

@Composable
private fun CompletedCard(
    state: MyChallengeState.Completed,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = MaterialTheme.colorScheme.onTertiaryContainer

    ChallengeBox(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        onClick = { onAction(HomeAction.MyChallengeClicked(state.id)) },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.core_designsystem_challenge_completed_message),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            ChallengeName(
                name = state.name,
                isTrueKaizen = state.isTrueKaizen,
                color = contentColor,
            )
            ChallengeDay(label = state.dayLabel, color = MaterialTheme.colorScheme.tertiary)
            LoadingButton(
                label = stringResource(Res.string.feature_home_archive_button),
                onClick = { onAction(HomeAction.ArchiveClicked(state.id)) },
                isLoading = state.isArchiving,
                colors = getQuietButtonColors(),
                shouldShrinkToText = true,
            )
        }
    }
}

@Composable
private fun FailedCard(
    state: MyChallengeState.Failed,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = MaterialTheme.colorScheme.onSurface

    ChallengeBox(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        onClick = { onAction(HomeAction.MyChallengeClicked(state.id)) },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ChallengeName(
                name = state.name,
                isTrueKaizen = state.isTrueKaizen,
                color = contentColor,
            )
            Text(
                text = state.message.asString(),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.undoHint != null) {
                // No `maxLines`: it says what the button does, and until when.
                Text(
                    text = state.undoHint.asString(),
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
                ForgetButton(
                    onClick = {
                        onAction(HomeAction.UndoFailureClicked(state.id, state.isLastDay))
                    },
                )
            }
        }
    }
}

@Composable
private fun ForgetButton(
    onClick: () -> Unit,
    isLoading: Boolean = false,
) {
    LoadingButton(
        label = stringResource(Res.string.core_designsystem_challenge_forget_button),
        onClick = onClick,
        isLoading = isLoading,
        colors = getQuietButtonColors(),
        shouldShrinkToText = true,
    )
}

/** Readable on every row color, without calling for a tap as the default button would. */
@Composable
private fun getQuietButtonColors() = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.primary,
)

/** The shape every challenge of home has, mine or a friend's: a tap opens its details. */
@Composable
internal fun ChallengeBox(
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HomeRowShape)
            .background(color)
            .clickable(onClick = onClick),
        content = content,
    )
}

@Composable
internal fun ChallengeName(
    name: String,
    isTrueKaizen: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            modifier = Modifier.weight(1f, fill = false),
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (isTrueKaizen) TrueKaizenMark()
    }
}

@Composable
internal fun ChallengeNote(text: UiText, color: Color) {
    Text(
        text = text.asString(),
        color = color,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
internal fun ChallengeDay(label: UiText, color: Color) {
    Text(
        text = label.asString(),
        modifier = Modifier.padding(start = 8.dp),
        color = color,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Preview
@Composable
private fun OngoingRowPreview() {
    PreviewTheme {
        OngoingRow(
            state = MyChallengeState.Ongoing(
                id = "1",
                name = "Run 3 km",
                isTrueKaizen = false,
                dayLabel = UiText.Raw("Day 45"),
                today = LocalDate(2026, 12, 22),
                isDone = false,
                isLastDay = false,
                timeLeft = UiText.Raw("2 h left"),
                pauseNotice = UiText.Raw("Paused from tomorrow."),
                lostLife = LostLifeState(isForgetting = false),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun PausedRowPreview() {
    PreviewTheme {
        PausedRow(
            state = MyChallengeState.Paused(
                id = "1",
                name = "Learn Spanish",
                isTrueKaizen = false,
                dayLabel = UiText.Raw("Day 90"),
                lostLife = null,
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun CompletedCardPreview() {
    PreviewTheme {
        CompletedCard(
            state = MyChallengeState.Completed(
                id = "1",
                name = "Write a journal",
                isTrueKaizen = true,
                dayLabel = UiText.Raw("Day 365"),
                isArchiving = false,
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FailedCardPreview() {
    PreviewTheme {
        FailedCard(
            state = MyChallengeState.Failed(
                id = "1",
                name = "No sugar",
                isTrueKaizen = true,
                message = UiText.Raw("Your kaizen stopped on day 200."),
                undoHint = UiText.Raw("Did you only forget to check? You have 5 h left to save it."),
                isLastDay = false,
            ),
            onAction = {},
        )
    }
}
