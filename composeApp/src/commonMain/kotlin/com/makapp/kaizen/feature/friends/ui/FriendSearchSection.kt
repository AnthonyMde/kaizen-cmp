package com.makapp.kaizen.feature.friends.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.FormErrorText
import com.makapp.kaizen.core.designsystem.component.PlaceholderText
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_friends_search_button_description
import kaizen.composeapp.generated.resources.feature_friends_search_label
import kaizen.composeapp.generated.resources.feature_friends_search_placeholder
import kaizen.composeapp.generated.resources.feature_friends_search_send_request_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** @param fieldModifier on the text field alone, for its focus. */
@Composable
internal fun FriendSearchSection(
    state: FriendSearchState,
    searchField: TextFieldState,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SearchTextField(
            state = state,
            searchField = searchField,
            onAction = onAction,
            modifier = fieldModifier,
        )
        when (val outcome = state.outcome) {
            is FriendSearchOutcome.Error -> FormErrorText(message = outcome.message.asString())
            is FriendSearchOutcome.Found -> FoundPerson(person = outcome, onAction = onAction)
            FriendSearchOutcome.Searching, null -> Unit
        }
    }
}

@Composable
private fun SearchTextField(
    state: FriendSearchState,
    searchField: TextFieldState,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        state = searchField,
        modifier = modifier.fillMaxWidth(),
        label = {
            Text(
                text = stringResource(Res.string.feature_friends_search_label),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        placeholder = {
            PlaceholderText(text = stringResource(Res.string.feature_friends_search_placeholder))
        },
        trailingIcon = {
            if (state.outcome == FriendSearchOutcome.Searching) {
                RowSpinner()
            } else if (state.isButtonShown) {
                IconButton(onClick = { onAction(FriendsAction.SearchClicked) }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(
                            Res.string.feature_friends_search_button_description,
                        ),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        isError = state.outcome is FriendSearchOutcome.Error,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        onKeyboardAction = { onAction(FriendsAction.SearchClicked) },
        lineLimits = TextFieldLineLimits.SingleLine,
        shape = RoundedCornerShape(16.dp),
    )
}

@Composable
private fun FoundPerson(
    person: FriendSearchOutcome.Found,
    onAction: (FriendsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                shape = PersonRowShape,
            )
            .heightIn(min = PersonRowMinHeight)
            .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(avatars[person.avatarIndex].image),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = person.name,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (person.relation != null) {
                Text(
                    text = person.relation.asString(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        when (val button = person.button) {
            is FoundPersonButton.SendRequest -> SendRequestButton(
                isLoading = button.isLoading,
                onClick = {
                    keyboard?.hide()
                    onAction(FriendsAction.SendRequestClicked(person.accountId))
                },
            )
            is FoundPersonButton.Accept -> AcceptButton(
                isLoading = button.isLoading,
                isEnabled = button.isEnabled,
                onClick = { onAction(FriendsAction.AcceptClicked(person.accountId)) },
            )
            null -> Unit
        }
    }
}

@Composable
private fun SendRequestButton(isLoading: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = !isLoading) {
        if (isLoading) {
            RowSpinner()
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(
                    Res.string.feature_friends_search_send_request_description,
                ),
            )
        }
    }
}

@Preview
@Composable
private fun FriendSearchSectionFoundPreview() {
    PreviewTheme {
        FriendSearchSection(
            state = FriendSearchState(
                isButtonShown = true,
                outcome = FriendSearchOutcome.Found(
                    accountId = "noah",
                    name = "Noah Petit",
                    avatarIndex = 8,
                    relation = null,
                    button = FoundPersonButton.SendRequest(isLoading = false),
                ),
            ),
            searchField = TextFieldState("@noah.climbs"),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FriendSearchSectionHasInvitedMePreview() {
    PreviewTheme {
        FriendSearchSection(
            state = FriendSearchState(
                isButtonShown = true,
                outcome = FriendSearchOutcome.Found(
                    accountId = "hugo",
                    name = "Hugo",
                    avatarIndex = 4,
                    relation = UiText.Raw("Sent you a friend request"),
                    button = FoundPersonButton.Accept(isLoading = false, isEnabled = true),
                ),
            ),
            searchField = TextFieldState("hugo_dev"),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun FriendSearchSectionErrorPreview() {
    PreviewTheme {
        FriendSearchSection(
            state = FriendSearchState(
                isButtonShown = true,
                outcome = FriendSearchOutcome.Error(
                    message = UiText.Raw("We cannot find this friend username."),
                ),
            ),
            searchField = TextFieldState("nobody"),
            onAction = {},
        )
    }
}
