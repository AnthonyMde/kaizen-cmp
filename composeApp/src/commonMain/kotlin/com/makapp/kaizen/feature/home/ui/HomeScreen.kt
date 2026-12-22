package com.makapp.kaizen.feature.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.FriendRequestsBadge
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_home_account_description
import kaizen.composeapp.generated.resources.feature_home_date
import kaizen.composeapp.generated.resources.feature_home_email_banner_text
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Of a challenge row and of every box that stands in its place. */
internal val HomeRowShape = RoundedCornerShape(16.dp)
internal val HomeRowMinHeight = 64.dp

@Composable
internal fun HomeScreen(
    onOpenAccount: () -> Unit,
    onOpenFriends: (isSearchFocused: Boolean) -> Unit,
    onCreateChallenge: () -> Unit,
    onOpenChallenge: (challengeId: String, isOwner: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onAction(HomeAction.ScreenStarted) }
    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is HomeEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
            is HomeEvent.ShowSuccess -> messageHostState.show(event.message, MessageType.Success)
        }
    }

    HomeContent(
        state = state,
        onAction = { action ->
            when (action) {
                HomeAction.AccountClicked -> onOpenAccount()
                HomeAction.CreateChallengeClicked -> onCreateChallenge()
                HomeAction.AddFriendClicked -> onOpenFriends(true)
                HomeAction.ChooseFavoritesClicked -> onOpenFriends(false)
                is HomeAction.MyChallengeClicked -> onOpenChallenge(action.challengeId, true)
                is HomeAction.FriendChallengeClicked -> onOpenChallenge(action.challengeId, false)
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
    )
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.dialog != null) HomeConfirmationDialog(state = state.dialog, onAction = onAction)
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            if (state.isOffline) OfflineBanner()
            HomeHeader(state = state.header, onAction = onAction)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 24.dp,
                    top = 8.dp,
                    end = 24.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.emailBanner != null) {
                    item(key = "email-banner") {
                        EmailBanner(
                            state = state.emailBanner,
                            onAction = onAction,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                myChallengeItems(state.myChallenges, onAction)
                item(key = "divider") {
                    HorizontalDivider(
                        modifier = Modifier
                            .animateItem()
                            .padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                friendItems(state.friends, onAction)
            }
        }
    }
}

@Composable
private fun HomeHeader(
    state: HomeHeaderState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val date = state.date?.let {
        stringResource(
            Res.string.feature_home_date,
            it.dayOfWeek.asString(),
            it.dayOfMonth,
            it.month.asString(),
            it.year,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date.orEmpty(),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
        AccountButton(
            avatarIndex = state.avatarIndex,
            friendRequestCount = state.friendRequestCount,
            onClick = { onAction(HomeAction.AccountClicked) },
        )
    }
}

@Composable
private fun AccountButton(
    avatarIndex: Int?,
    friendRequestCount: Int?,
    onClick: () -> Unit,
) {
    val description = stringResource(Res.string.feature_home_account_description)

    BadgedBox(
        badge = {
            if (friendRequestCount != null) FriendRequestsBadge(count = friendRequestCount)
        },
    ) {
        // On the avatar only: its round clip would cut the badge.
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
        ) {
            // The account stays reachable without its avatar: it holds the sign-out.
            if (avatarIndex != null) {
                Image(
                    painter = painterResource(avatars[avatarIndex].image),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun EmailBanner(
    state: EmailBannerState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, HomeRowShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // No `maxLines`: it says what to do.
        Text(
            text = stringResource(Res.string.feature_home_email_banner_text),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        LoadingButton(
            label = state.buttonLabel.asString(),
            onClick = { onAction(HomeAction.SendEmailClicked) },
            isLoading = state.isSending,
            isEnabled = state.isButtonEnabled,
            shouldShrinkToText = true,
        )
    }
}

@Composable
internal fun HomeRowPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(HomeRowMinHeight)
            .background(MaterialTheme.colorScheme.surfaceContainer, HomeRowShape),
    )
}

@Composable
internal fun HomeMessage(
    text: String,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, HomeRowShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        end()
    }
}

@Composable
private fun HomeConfirmationDialog(state: HomeDialogState, onAction: (HomeAction) -> Unit) {
    ConfirmationModal(
        title = state.title.asString(),
        subtitle = state.message.asString(),
        confirmLabel = state.confirmLabel.asString(),
        onConfirmClick = { onAction(HomeAction.DialogConfirmed) },
        onDismiss = { onAction(HomeAction.DialogDismissed) },
        isLoading = state.isSubmitting,
        error = state.error?.asString(),
    )
}

private val PreviewHeader = HomeHeaderState(
    date = HomeDateState(
        dayOfWeek = UiText.Raw("Tue"),
        dayOfMonth = 22,
        month = UiText.Raw("December"),
        year = 2026,
    ),
    avatarIndex = 0,
    friendRequestCount = 1,
)

@Preview
@Composable
private fun HomeContentPreview() {
    PreviewTheme {
        HomeContent(
            state = HomeUiState(
                isOffline = false,
                header = PreviewHeader,
                emailBanner = EmailBannerState(
                    buttonLabel = UiText.Raw("Send the email again"),
                    isSending = false,
                    isButtonEnabled = true,
                ),
                myChallenges = MyChallengesState(
                    loadError = null,
                    content = MyChallengesContentState.Loaded(
                        persistentListOf(
                            MyChallengeState.Ongoing(
                                id = "1",
                                name = "Read 10 pages",
                                isTrueKaizen = true,
                                dayLabel = UiText.Raw("Day 128"),
                                today = LocalDate(2026, 12, 22),
                                isDone = true,
                                isLastDay = false,
                                timeLeft = null,
                                pauseNotice = null,
                                lostLife = null,
                            ),
                        ),
                    ),
                ),
                friends = HomeFriendsState(
                    loadError = null,
                    content = HomeFriendsContentState.Loaded(
                        persistentListOf(
                            HomeFriendState(
                                id = "2",
                                name = "Tom",
                                avatarIndex = 7,
                                challenges = FriendChallengesState.Empty(
                                    UiText.Raw("Tom has no ongoing kaizen any more"),
                                ),
                            ),
                        ),
                    ),
                ),
                dialog = null,
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentOfflinePreview() {
    PreviewTheme {
        HomeContent(
            state = HomeUiState(
                isOffline = true,
                header = HomeHeaderState(date = null, avatarIndex = null, friendRequestCount = null),
                emailBanner = null,
                myChallenges = MyChallengesState(
                    loadError = null,
                    content = MyChallengesContentState.Unavailable,
                ),
                friends = HomeFriendsState(
                    loadError = null,
                    content = HomeFriendsContentState.Unavailable,
                ),
                dialog = null,
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun HomeContentEmptyPreview() {
    PreviewTheme {
        HomeContent(
            state = HomeUiState(
                isOffline = false,
                header = PreviewHeader,
                emailBanner = null,
                myChallenges = MyChallengesState(
                    loadError = null,
                    content = MyChallengesContentState.NeverStarted,
                ),
                friends = HomeFriendsState(
                    loadError = null,
                    content = HomeFriendsContentState.NoFriend,
                ),
                dialog = null,
            ),
            onAction = {},
        )
    }
}
