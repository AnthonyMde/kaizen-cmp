package com.makapp.kaizen.feature.friends.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.makapp.kaizen.core.designsystem.CollectAsEventWithLifecycle
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.clearFocusOnTap
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.ConfirmationModal
import com.makapp.kaizen.core.designsystem.component.ConfirmationModalType
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.LocalMessageHostState
import com.makapp.kaizen.core.designsystem.component.MessageType
import com.makapp.kaizen.core.designsystem.component.OfflineBanner
import com.makapp.kaizen.core.designsystem.component.SectionMessage
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.cancel_icon
import kaizen.composeapp.generated.resources.feature_friends_list_empty
import kaizen.composeapp.generated.resources.feature_friends_list_star_explanation
import kaizen.composeapp.generated.resources.feature_friends_list_title
import kaizen.composeapp.generated.resources.feature_friends_list_unavailable
import kaizen.composeapp.generated.resources.feature_friends_options_description
import kaizen.composeapp.generated.resources.feature_friends_remove_button
import kaizen.composeapp.generated.resources.feature_friends_remove_dialog_button
import kaizen.composeapp.generated.resources.feature_friends_remove_dialog_title
import kaizen.composeapp.generated.resources.feature_friends_request_cancel_description
import kaizen.composeapp.generated.resources.feature_friends_request_decline_description
import kaizen.composeapp.generated.resources.feature_friends_title
import kaizen.composeapp.generated.resources.filled_star_icon
import kaizen.composeapp.generated.resources.outlined_star_icon
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun FriendsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isSearchFocused: Boolean = false,
    viewModel: FriendsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messageHostState = LocalMessageHostState.current

    viewModel.events.CollectAsEventWithLifecycle { event ->
        when (event) {
            is FriendsEvent.ShowError -> messageHostState.show(event.message, MessageType.Error)
            is FriendsEvent.ShowSuccess -> messageHostState.show(event.message, MessageType.Success)
        }
    }

    FriendsContent(
        state = state,
        searchField = viewModel.searchField,
        onAction = { action ->
            when (action) {
                FriendsAction.BackClicked -> onBack()
                else -> viewModel.onAction(action)
            }
        },
        modifier = modifier,
        isSearchFocused = isSearchFocused,
    )
}

@Composable
internal fun FriendsContent(
    state: FriendsUiState,
    searchField: TextFieldState,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
    isSearchFocused: Boolean = false,
) {
    // Saved here, not in the list item: scrolled out of sight and back, the item starts again and
    // would open the keyboard, as a rotation would.
    var shouldFocusSearch by rememberSaveable { mutableStateOf(isSearchFocused) }

    if (state.removal != null) RemoveFriendDialog(state = state.removal, onAction = onAction)
    Scaffold(
        modifier = modifier.clearFocusOnTap(),
        topBar = {
            BackTopBar(
                title = stringResource(Res.string.feature_friends_title),
                onBackClick = { onAction(FriendsAction.BackClicked) },
            )
        },
        // The keyboard included: the end of the list stays reachable above it.
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            if (state.isOffline) OfflineBanner()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 24.dp,
                    top = 16.dp,
                    end = 24.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "search") {
                    val focusRequester = remember { FocusRequester() }

                    LaunchedEffect(Unit) {
                        if (shouldFocusSearch) {
                            focusRequester.requestFocus()
                            shouldFocusSearch = false
                        }
                    }
                    FriendSearchSection(
                        state = state.search,
                        searchField = searchField,
                        onAction = onAction,
                        fieldModifier = Modifier.focusRequester(focusRequester),
                    )
                }
                if (state.loadError != null) {
                    item(key = "load-error") {
                        FormErrorText(
                            message = state.loadError.asString(),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (state.requests != null) requestItems(state.requests, onAction)
                friendItems(state.friends, onAction)
            }
        }
    }
}

private fun LazyListScope.requestItems(
    state: FriendRequestsState,
    onAction: (FriendsAction) -> Unit,
) {
    item(key = "requests-title") {
        SectionTitle(text = state.title.asString(), modifier = Modifier.animateItem())
    }
    items(items = state.received, key = { "received-${it.accountId}" }) { row ->
        ReceivedRequestItem(row = row, onAction = onAction, modifier = Modifier.animateItem())
    }
    if (state.isDividerShown) {
        item(key = "requests-divider") {
            HorizontalDivider(
                modifier = Modifier
                    .animateItem()
                    .width(120.dp),
            )
        }
    }
    items(items = state.sent, key = { "sent-${it.accountId}" }) { row ->
        SentRequestItem(row = row, onAction = onAction, modifier = Modifier.animateItem())
    }
}

private fun LazyListScope.friendItems(
    state: FriendListState,
    onAction: (FriendsAction) -> Unit,
) {
    item(key = "friends-title") {
        SectionTitle(
            text = stringResource(Res.string.feature_friends_list_title),
            modifier = Modifier.animateItem(),
        )
    }
    when (state) {
        FriendListState.Loading -> items(count = 3, key = { "friends-loading-$it" }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PersonRowMinHeight)
                    .background(MaterialTheme.colorScheme.surfaceContainer, PersonRowShape),
            )
        }
        FriendListState.Unavailable -> item(key = "friends-unavailable") {
            SectionMessage(text = stringResource(Res.string.feature_friends_list_unavailable))
        }
        FriendListState.Empty -> item(key = "friends-empty") {
            SectionMessage(text = stringResource(Res.string.feature_friends_list_empty))
        }
        is FriendListState.Loaded -> {
            // Even with starred friends: shown and hidden as stars change, it would move the row
            // the user is about to touch.
            item(key = "friends-star-explanation") {
                Text(
                    text = stringResource(Res.string.feature_friends_list_star_explanation),
                    modifier = Modifier.animateItem(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(items = state.rows, key = { "friend-${it.accountId}" }) { row ->
                FriendItem(row = row, onAction = onAction, modifier = Modifier.animateItem())
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ReceivedRequestItem(
    row: ReceivedRequestRow,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PersonRow(label = row.name, avatarIndex = row.avatarIndex, modifier = modifier) {
        AcceptButton(
            isLoading = row.answerInProgress == RequestAnswer.Accept,
            isEnabled = row.answerInProgress == null,
            onClick = { onAction(FriendsAction.AcceptClicked(row.accountId)) },
        )
        IconButton(
            onClick = { onAction(FriendsAction.DeclineClicked(row.accountId)) },
            enabled = row.answerInProgress == null,
        ) {
            if (row.answerInProgress == RequestAnswer.Decline) {
                RowSpinner()
            } else {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(
                        Res.string.feature_friends_request_decline_description,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SentRequestItem(
    row: SentRequestRow,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    PersonRow(
        label = row.label.asString(),
        avatarIndex = row.avatarIndex,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceDim,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        IconButton(
            onClick = { onAction(FriendsAction.CancelRequestClicked(row.accountId)) },
            enabled = !row.isCanceling,
        ) {
            if (row.isCanceling) {
                RowSpinner()
            } else {
                Icon(
                    painter = painterResource(Res.drawable.cancel_icon),
                    contentDescription = stringResource(
                        Res.string.feature_friends_request_cancel_description,
                    ),
                    tint = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun FriendItem(
    row: FriendRow,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var isMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        PersonRow(
            label = row.name,
            avatarIndex = row.avatarIndex,
            modifier = Modifier
                .clip(PersonRowShape)
                .clickable(
                    onClickLabel = stringResource(Res.string.feature_friends_options_description),
                    role = Role.Button,
                    onClick = {
                        focusManager.clearFocus()
                        isMenuOpen = true
                    },
                ),
        ) {
            FavoriteButton(row = row, onAction = onAction)
        }
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.feature_friends_remove_button),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                onClick = {
                    isMenuOpen = false
                    onAction(FriendsAction.RemoveClicked(row.accountId, row.name))
                },
            )
        }
    }
}

@Composable
private fun FavoriteButton(row: FriendRow, onAction: (FriendsAction) -> Unit) {
    val description = row.favoriteDescription.asString()

    IconToggleButton(
        checked = row.isFavorite,
        onCheckedChange = { onAction(FriendsAction.FavoriteToggled(row.accountId, it)) },
        // On the button: the spinner takes the icon's place while the change is sent.
        modifier = Modifier.semantics { contentDescription = description },
        enabled = !row.isFavoriteChanging,
        colors = IconButtonDefaults.iconToggleButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.primary,
        ),
    ) {
        if (row.isFavoriteChanging) {
            RowSpinner()
        } else {
            Icon(
                painter = painterResource(
                    if (row.isFavorite) {
                        Res.drawable.filled_star_icon
                    } else {
                        Res.drawable.outlined_star_icon
                    },
                ),
                contentDescription = null,
            )
        }
    }
}

@Composable
private fun RemoveFriendDialog(
    state: FriendRemovalState,
    onAction: (FriendsAction) -> Unit,
) {
    ConfirmationModal(
        title = stringResource(Res.string.feature_friends_remove_dialog_title),
        subtitle = state.subtitle.asString(),
        confirmLabel = stringResource(Res.string.feature_friends_remove_dialog_button),
        onConfirmClick = { onAction(FriendsAction.RemoveConfirmed) },
        onDismiss = { onAction(FriendsAction.RemoveDismissed) },
        isLoading = state.isRemoving,
        error = state.error?.asString(),
        type = ConfirmationModalType.Danger,
    )
}

@Preview
@Composable
private fun FriendsContentPreview() {
    PreviewTheme {
        FriendsContent(
            state = getPreviewState(
                requests = FriendRequestsState(
                    title = UiText.Raw("Friend requests (2)"),
                    received = persistentListOf(
                        ReceivedRequestRow(
                            accountId = "hugo",
                            name = "Hugo",
                            avatarIndex = 4,
                            answerInProgress = null,
                        ),
                    ),
                    sent = persistentListOf(
                        SentRequestRow(
                            accountId = "maya",
                            label = UiText.Raw("Waiting for maya’s answer"),
                            avatarIndex = 1,
                            isCanceling = false,
                        ),
                    ),
                    isDividerShown = true,
                ),
                friends = FriendListState.Loaded(
                    rows = persistentListOf(
                        FriendRow(
                            accountId = "ines",
                            name = "Inès Bernard",
                            avatarIndex = 3,
                            isFavorite = true,
                            isFavoriteChanging = false,
                            favoriteDescription = UiText.Raw("Show Inès Bernard on the home screen"),
                        ),
                        FriendRow(
                            accountId = "leo",
                            name = "Léo",
                            avatarIndex = 5,
                            isFavorite = false,
                            isFavoriteChanging = true,
                            favoriteDescription = UiText.Raw("Show Léo on the home screen"),
                        ),
                    ),
                ),
            ),
            searchField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FriendsContentEmptyPreview() {
    PreviewTheme {
        FriendsContent(
            state = getPreviewState(friends = FriendListState.Empty),
            searchField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FriendsContentOfflinePreview() {
    PreviewTheme {
        FriendsContent(
            state = getPreviewState(friends = FriendListState.Unavailable, isOffline = true),
            searchField = TextFieldState(),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun RemoveFriendDialogPreview() {
    PreviewTheme {
        RemoveFriendDialog(
            state = FriendRemovalState(
                subtitle = UiText.Raw("Léo and you will no longer see each other’s kaizen."),
                isRemoving = false,
                error = null,
            ),
            onAction = {},
        )
    }
}

private fun getPreviewState(
    friends: FriendListState,
    requests: FriendRequestsState? = null,
    isOffline: Boolean = false,
) = FriendsUiState(
    isOffline = isOffline,
    loadError = null,
    search = FriendSearchState(isButtonShown = false, outcome = null),
    requests = requests,
    friends = friends,
    removal = null,
)
