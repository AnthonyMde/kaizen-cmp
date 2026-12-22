package com.makapp.kaizen.feature.challenge.ui.archives

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.SectionMessage
import com.makapp.kaizen.core.designsystem.component.TrueKaizenMark
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import com.makapp.kaizen.core.designsystem.theme.customColors
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_challenge_archives_empty_subtitle
import kaizen.composeapp.generated.resources.feature_challenge_archives_empty_title
import kaizen.composeapp.generated.resources.feature_challenge_archives_title
import kaizen.composeapp.generated.resources.feature_challenge_archives_unavailable
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ArchivesScreen(
    onOpenChallenge: (challengeId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArchivesViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ArchivesContent(
        state = state,
        onAction = { action ->
            when (action) {
                ArchivesAction.BackClicked -> onBack()
                is ArchivesAction.ChallengeClicked -> onOpenChallenge(action.challengeId)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun ArchivesContent(
    state: ArchivesUiState,
    onAction: (ArchivesAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            BackTopBar(
                title = stringResource(Res.string.feature_challenge_archives_title),
                onBackClick = { onAction(ArchivesAction.BackClicked) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            if (state.isOffline) OfflineBanner()
            if (state.loadError != null) {
                FormErrorText(
                    message = state.loadError.asString(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center,
                )
            }
            when (val content = state.content) {
                ArchivesContentState.Placeholder -> ArchivesPlaceholder()
                ArchivesContentState.Unavailable -> SectionMessage(
                    text = stringResource(Res.string.feature_challenge_archives_unavailable),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                )
                ArchivesContentState.Empty -> EmptyArchives(modifier = Modifier.fillMaxSize())
                is ArchivesContentState.Sections -> ArchiveList(
                    state = content,
                    onAction = onAction,
                    bottomPadding = innerPadding.calculateBottomPadding(),
                )
            }
        }
    }
}

@Composable
private fun ArchiveList(
    state: ArchivesContentState.Sections,
    onAction: (ArchivesAction) -> Unit,
    bottomPadding: Dp,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 24.dp,
            end = 16.dp,
            bottom = 24.dp + bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.sections.forEach { section ->
            item {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = section.title.asString(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 24.dp))
                }
            }
            items(section.rows, key = { it.id }) { row ->
                ArchivedChallengeRow(
                    state = row,
                    onClick = { onAction(ArchivesAction.ChallengeClicked(row.id)) },
                )
            }
        }
    }
}

@Composable
private fun ArchivedChallengeRow(
    state: ArchivedChallengeState,
    onClick: () -> Unit,
) {
    val isFailed = state.end == ArchivedEnd.Failed
    val textColor = when (state.end) {
        ArchivedEnd.Completed -> MaterialTheme.colorScheme.onTertiaryContainer
        ArchivedEnd.GivenUp -> MaterialTheme.colorScheme.onSecondaryContainer
        ArchivedEnd.Failed -> MaterialTheme.colorScheme.outlineVariant
    }

    // Narrower than this, a name of the longest length no longer shows whole in two lines.
    val nameMinWidth = 130.dp * LocalDensity.current.fontScale

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .background(
                if (state.end == ArchivedEnd.Completed) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            )
            // The veil of a failed row stays behind its content, which would not be readable under it.
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = if (isFailed) 0.6f else 0f))
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        // The mark sits beside the name, and goes under one which needs the whole width.
        FlowRow(
            modifier = Modifier
                .weight(1f)
                .widthIn(min = nameMinWidth),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.name,
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (state.isTrueKaizen) {
                TrueKaizenMark(
                    color = if (isFailed) {
                        MaterialTheme.colorScheme.inversePrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        }
        // Together, so that both go under a name which needs the whole width.
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.dayReached.asString(),
                color = textColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (isFailed) {
                FailedStamp(label = state.endLabel.asString())
            } else {
                Text(
                    text = state.endLabel.asString(),
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun FailedStamp(label: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.customColors.failedStamp

    Text(
        text = label,
        modifier = modifier
            .drawBehind {
                val rule = Size(width = size.width, height = 1.5.dp.toPx())

                drawRect(color = color, size = rule)
                drawRect(color = color, topLeft = Offset(0f, size.height - rule.height), size = rule)
            }
            .padding(horizontal = 2.dp, vertical = 2.dp),
        color = color,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun EmptyArchives(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.feature_challenge_archives_empty_title),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(Res.string.feature_challenge_archives_empty_subtitle),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ArchivesPlaceholder() {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            )
        }
    }
}

@Preview
@Composable
private fun ArchivesContentPreview() {
    PreviewTheme {
        ArchivesContent(
            state = ArchivesUiState(
                isOffline = false,
                loadError = null,
                content = ArchivesContentState.Sections(
                    persistentListOf(
                        ArchiveSectionState(
                            title = UiText.Raw("Completed"),
                            rows = persistentListOf(
                                ArchivedChallengeState(
                                    id = "1",
                                    name = "Cold shower",
                                    dayReached = UiText.Raw("Day 365"),
                                    isTrueKaizen = true,
                                    end = ArchivedEnd.Completed,
                                    endLabel = UiText.Raw("Done"),
                                ),
                            ),
                        ),
                        ArchiveSectionState(
                            title = UiText.Raw("Failed"),
                            rows = persistentListOf(
                                ArchivedChallengeState(
                                    id = "2",
                                    name = "Wake up at 6",
                                    dayReached = UiText.Raw("Day 12"),
                                    isTrueKaizen = true,
                                    end = ArchivedEnd.Failed,
                                    endLabel = UiText.Raw("FAILED"),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun ArchivesContentEmptyPreview() {
    PreviewTheme {
        ArchivesContent(
            state = ArchivesUiState(
                isOffline = false,
                loadError = null,
                content = ArchivesContentState.Empty,
            ),
            onAction = {},
        )
    }
}
