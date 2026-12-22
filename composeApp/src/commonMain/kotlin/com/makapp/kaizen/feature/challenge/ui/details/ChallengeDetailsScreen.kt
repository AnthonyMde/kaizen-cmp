package com.makapp.kaizen.feature.challenge.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.SectionMessage
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_challenge_forget_button
import kaizen.composeapp.generated.resources.core_designsystem_challenge_not_found
import kaizen.composeapp.generated.resources.feature_challenge_details_back_button
import kaizen.composeapp.generated.resources.feature_challenge_details_commitment_title
import kaizen.composeapp.generated.resources.feature_challenge_details_menu_delete
import kaizen.composeapp.generated.resources.feature_challenge_details_menu_description
import kaizen.composeapp.generated.resources.feature_challenge_details_menu_rename
import kaizen.composeapp.generated.resources.feature_challenge_details_motivation_title
import kaizen.composeapp.generated.resources.feature_challenge_details_sheet_give_up_button
import kaizen.composeapp.generated.resources.feature_challenge_details_today_label
import kaizen.composeapp.generated.resources.feature_challenge_details_unavailable
import kaizen.composeapp.generated.resources.ic_bin_outlined
import kaizen.composeapp.generated.resources.ic_pen_outlined
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun ChallengeDetailsScreen(
    challengeId: String,
    isOwner: Boolean,
    onBack: () -> Unit,
    onEditInfos: () -> Unit,
    onEditMotivation: () -> Unit,
    onEditCommitment: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChallengeDetailsViewModel = koinViewModel { parametersOf(challengeId, isOwner) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            ChallengeDetailsEvent.Deleted -> onBack()
            is ChallengeDetailsEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
            is ChallengeDetailsEvent.ShowSuccess ->
                messageHostState.show(event.message, MessageType.Success)
        }
    }

    ChallengeDetailsContent(
        state = state,
        onAction = { action ->
            when (action) {
                ChallengeDetailsAction.BackClicked -> onBack()
                ChallengeDetailsAction.RenameClicked -> onEditInfos()
                ChallengeDetailsAction.LivesClicked -> onEditInfos()
                ChallengeDetailsAction.MotivationClicked -> onEditMotivation()
                ChallengeDetailsAction.CommitmentClicked -> onEditCommitment()
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun ChallengeDetailsContent(
    state: ChallengeDetailsUiState,
    onAction: (ChallengeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val loaded = state.content as? ChallengeDetailsContentState.Loaded

    Scaffold(
        modifier = modifier,
        topBar = {
            BackTopBar(
                title = loaded?.name.orEmpty(),
                onBackClick = { onAction(ChallengeDetailsAction.BackClicked) },
                actions = {
                    if (loaded?.canDelete == true) {
                        DetailsMenu(canRename = loaded.canRename, onAction = onAction)
                    }
                },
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

            // The whole screen: a deleted challenge has nothing left to show.
            if (state.content == ChallengeDetailsContentState.NotFound) {
                NotFoundMessage(
                    onBackClick = { onAction(ChallengeDetailsAction.BackClicked) },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.loadError != null) {
                        FormErrorText(message = state.loadError.asString(), textAlign = TextAlign.Center)
                    }
                    if (state.content == ChallengeDetailsContentState.Placeholder) DetailsPlaceholder()
                    if (state.content == ChallengeDetailsContentState.Unavailable) {
                        SectionMessage(
                            text = stringResource(Res.string.feature_challenge_details_unavailable),
                        )
                    }
                    if (loaded != null) LoadedDetails(state = loaded, onAction = onAction)
                }
            }
        }
    }
}

@Composable
private fun LoadedDetails(
    state: ChallengeDetailsContentState.Loaded,
    onAction: (ChallengeDetailsAction) -> Unit,
) {
    ChallengeDashboardCard(state = state.dashboard, onAction = onAction)
    if (state.today != null) {
        TodayRow(state = state.today, onAction = onAction)
    }
    if (state.commitment != null) {
        TextBox(
            title = stringResource(Res.string.feature_challenge_details_commitment_title),
            state = state.commitment,
            onClick = { onAction(ChallengeDetailsAction.CommitmentClicked) },
        )
    }
    if (state.motivation != null) {
        TextBox(
            title = stringResource(Res.string.feature_challenge_details_motivation_title),
            state = state.motivation,
            onClick = { onAction(ChallengeDetailsAction.MotivationClicked) },
        )
    }
    if (state.forget != null) {
        ForgetSection(state = state.forget, onAction = onAction)
    }
    if (state.statusSheet != null) {
        StatusSheet(state = state.statusSheet, onAction = onAction)
    }
    if (state.dialog != null) {
        ConfirmationModal(
            title = state.dialog.title.asString(),
            subtitle = state.dialog.message.asString(),
            confirmLabel = state.dialog.confirmLabel.asString(),
            onConfirmClick = { onAction(ChallengeDetailsAction.DialogConfirmed) },
            onDismiss = { onAction(ChallengeDetailsAction.DialogDismissed) },
            isLoading = state.dialog.isSubmitting,
            error = state.dialog.error?.asString(),
            type = state.dialog.type,
        )
    }
}

@Composable
private fun DetailsMenu(
    canRename: Boolean,
    onAction: (ChallengeDetailsAction) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(Res.string.feature_challenge_details_menu_description),
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
        ) {
            if (canRename) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(Res.string.feature_challenge_details_menu_rename),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    onClick = {
                        isExpanded = false
                        onAction(ChallengeDetailsAction.RenameClicked)
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_pen_outlined),
                            contentDescription = null,
                        )
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.feature_challenge_details_menu_delete),
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                onClick = {
                    isExpanded = false
                    onAction(ChallengeDetailsAction.DeleteClicked)
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(Res.drawable.ic_bin_outlined),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
            )
        }
    }
}

@Composable
private fun TodayRow(
    state: TodayState,
    onAction: (ChallengeDetailsAction) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (state.isDone) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            )
            .toggleable(
                value = state.isDone,
                enabled = !state.isSaving,
                role = Role.Checkbox,
                onValueChange = { isDone ->
                    onAction(
                        ChallengeDetailsAction.TodayToggled(
                            day = state.day,
                            isDone = isDone,
                            isLastDay = state.isLastDay,
                        ),
                    )
                },
            )
            .heightIn(min = 64.dp)
            .padding(start = 8.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Checkbox(
                    checked = state.isDone,
                    // The whole row is the checkbox.
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.tertiary),
                )
            }
        }
        Text(
            text = stringResource(Res.string.feature_challenge_details_today_label),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (state.timeLeft != null) {
            Text(
                text = state.timeLeft.asString(),
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TextBox(
    title: String,
    state: TextBoxState,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = state.isClickable, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelLarge,
        )
        // No `maxLines`: the whole text of the user is shown, the screen scrolls.
        Text(
            text = state.text.asString(),
            color = if (state.isInvitation) {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ForgetSection(
    state: ForgetState,
    onAction: (ChallengeDetailsAction) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LoadingButton(
            label = stringResource(Res.string.core_designsystem_challenge_forget_button),
            onClick = { onAction(ChallengeDetailsAction.ForgetClicked(state.isUndoingFailure)) },
            isLoading = state.isSubmitting,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ),
            shouldShrinkToText = true,
        )
        // No `maxLines`: it says what the button does.
        Text(
            text = state.message.asString(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusSheet(
    state: StatusSheetState,
    onAction: (ChallengeDetailsAction) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = { onAction(ChallengeDetailsAction.StatusSheetDismissed) }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.change != null) {
                Button(
                    onClick = { onAction(state.change.action) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.change.label.asString(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(
                onClick = { onAction(ChallengeDetailsAction.GiveUpClicked) },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(
                    text = stringResource(Res.string.feature_challenge_details_sheet_give_up_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NotFoundMessage(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.core_designsystem_challenge_not_found),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
        )
        Button(onClick = onBackClick) {
            Text(
                text = stringResource(Res.string.feature_challenge_details_back_button),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DetailsPlaceholder() {
    listOf(280.dp, 96.dp, 96.dp).forEach { height ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        )
    }
}

@Preview
@Composable
private fun ChallengeDetailsContentPreview() {
    PreviewTheme {
        ChallengeDetailsContent(
            state = ChallengeDetailsUiState(
                isOffline = false,
                loadError = null,
                content = ChallengeDetailsContentState.Loaded(
                    name = "Run 3 km",
                    canRename = true,
                    canDelete = true,
                    dashboard = DashboardState(
                        startDate = "08/11/2026",
                        dayNumber = 45,
                        dayUnit = UiText.Raw("days"),
                        yearProgress = 0.12f,
                        lives = LivesState(
                            icon = LivesIcon.HeartPlus,
                            count = "2/3",
                            description = UiText.Raw("Remaining lives: 2 of 3. Lives can be added."),
                            isClickable = true,
                        ),
                        statusLabel = UiText.Raw("Ongoing"),
                        isStatusMuted = false,
                        isStatusClickable = true,
                        pauseNotice = null,
                    ),
                    today = TodayState(
                        day = LocalDate(2026, 12, 22),
                        isDone = false,
                        isLastDay = false,
                        isSaving = false,
                        timeLeft = UiText.Raw("2 h left"),
                    ),
                    forget = ForgetState(
                        message = UiText.Raw("Yesterday will count as done. Possible for 2 h more."),
                        isUndoingFailure = false,
                        isSubmitting = false,
                    ),
                    commitment = TextBoxState(
                        text = UiText.Raw("1 km, even on a bad day."),
                        isInvitation = false,
                        isClickable = true,
                    ),
                    motivation = TextBoxState(
                        text = UiText.Raw("Describe what do you expect from this adventure."),
                        isInvitation = true,
                        isClickable = true,
                    ),
                    statusSheet = null,
                    dialog = null,
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun ChallengeDetailsContentOfflinePreview() {
    PreviewTheme {
        ChallengeDetailsContent(
            state = ChallengeDetailsUiState(
                isOffline = true,
                loadError = null,
                content = ChallengeDetailsContentState.Placeholder,
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun ChallengeDetailsContentNotFoundPreview() {
    PreviewTheme {
        ChallengeDetailsContent(
            state = ChallengeDetailsUiState(
                isOffline = false,
                loadError = null,
                content = ChallengeDetailsContentState.NotFound,
            ),
            onAction = {},
        )
    }
}
