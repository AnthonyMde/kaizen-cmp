package com.makapp.kaizen.feature.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_home_favorites_empty
import kaizen.composeapp.generated.resources.feature_home_favorites_empty_button
import kaizen.composeapp.generated.resources.feature_home_friend_unavailable
import kaizen.composeapp.generated.resources.feature_home_friends_empty
import kaizen.composeapp.generated.resources.feature_home_friends_empty_button
import kaizen.composeapp.generated.resources.feature_home_friends_unavailable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal fun LazyListScope.friendItems(
    state: HomeFriendsState,
    onAction: (HomeAction) -> Unit,
) {
    if (state.loadError != null) {
        item(key = "friends-load-error") {
            FormErrorText(
                message = state.loadError.asString(),
                modifier = Modifier.animateItem(),
                textAlign = TextAlign.Center,
            )
        }
    }
    when (state.content) {
        HomeFriendsContentState.Loading -> items(count = 2, key = { "friends-loading-$it" }) {
            HomeRowPlaceholder()
        }
        HomeFriendsContentState.Unavailable -> item(key = "friends-unavailable") {
            HomeMessage(text = stringResource(Res.string.feature_home_friends_unavailable))
        }
        HomeFriendsContentState.NoFriend -> item(key = "friends-empty") {
            HomeMessage(text = stringResource(Res.string.feature_home_friends_empty)) {
                EmptyViewButton(
                    label = stringResource(Res.string.feature_home_friends_empty_button),
                    onClick = { onAction(HomeAction.AddFriendClicked) },
                )
            }
        }
        HomeFriendsContentState.NoFavorite -> item(key = "favorites-empty") {
            HomeMessage(text = stringResource(Res.string.feature_home_favorites_empty)) {
                EmptyViewButton(
                    label = stringResource(Res.string.feature_home_favorites_empty_button),
                    onClick = { onAction(HomeAction.ChooseFavoritesClicked) },
                )
            }
        }
        is HomeFriendsContentState.Loaded -> state.content.friends.forEach { friend ->
            item(key = "friend-${friend.id}") {
                FriendTitle(
                    name = friend.name,
                    avatarIndex = friend.avatarIndex,
                    modifier = Modifier.animateItem(),
                )
            }
            when (friend.challenges) {
                FriendChallengesState.Loading -> item(key = "friend-loading-${friend.id}") {
                    HomeRowPlaceholder()
                }
                FriendChallengesState.Unavailable -> item(key = "friend-unavailable-${friend.id}") {
                    HomeMessage(text = stringResource(Res.string.feature_home_friend_unavailable))
                }
                is FriendChallengesState.Empty -> item(key = "friend-empty-${friend.id}") {
                    HomeMessage(
                        text = friend.challenges.message.asString(),
                        modifier = Modifier.animateItem(),
                    )
                }
                is FriendChallengesState.Loaded -> items(
                    items = friend.challenges.rows,
                    key = { "friend-challenge-${it.id}" },
                ) { row ->
                    FriendChallengeRow(
                        state = row,
                        onClick = { onAction(HomeAction.FriendChallengeClicked(row.id)) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyViewButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick) {
        Text(
            text = label,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FriendTitle(
    name: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(avatars[avatarIndex].image),
                contentDescription = null,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape),
            )
            Text(
                text = name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        HorizontalDivider(
            modifier = Modifier.width(120.dp),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun FriendChallengeRow(
    state: FriendChallengeState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val containerColor = when (state.progress) {
        FriendProgress.NotDone -> colorScheme.secondaryContainer
        FriendProgress.Done -> colorScheme.tertiaryContainer
        FriendProgress.Paused -> colorScheme.surfaceContainerHigh
        FriendProgress.Failed -> colorScheme.surfaceContainerHighest
    }
    val contentColor = when (state.progress) {
        FriendProgress.NotDone -> colorScheme.onSecondaryContainer
        FriendProgress.Done -> colorScheme.onTertiaryContainer
        FriendProgress.Paused -> colorScheme.onSurfaceVariant
        FriendProgress.Failed -> colorScheme.onSurface
    }
    // On screen, only the color tells whether today is done.
    val progressDescription = state.progressDescription?.asString()

    ChallengeBox(
        color = containerColor,
        onClick = onClick,
        modifier = modifier.semantics {
            if (progressDescription != null) stateDescription = progressDescription
        },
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
                if (state.note != null) ChallengeNote(state.note, contentColor)
            }
            if (state.dayLabel != null) ChallengeDay(label = state.dayLabel, color = contentColor)
        }
    }
}

@Preview
@Composable
private fun FriendChallengeRowPreview() {
    PreviewTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FriendTitle(name = "Tom", avatarIndex = 7)
            FriendChallengeRow(
                state = FriendChallengeState(
                    id = "1",
                    name = "50 push-ups",
                    isTrueKaizen = true,
                    progress = FriendProgress.Done,
                    dayLabel = UiText.Raw("Day 210"),
                    note = null,
                    progressDescription = null,
                ),
                onClick = {},
            )
            FriendChallengeRow(
                state = FriendChallengeState(
                    id = "2",
                    name = "No phone in bed",
                    isTrueKaizen = true,
                    progress = FriendProgress.Failed,
                    dayLabel = null,
                    note = UiText.Raw("Tom’s challenge stopped on day 200"),
                    progressDescription = null,
                ),
                onClick = {},
            )
        }
    }
}
