package com.makapp.kaizen.core.designsystem.component

import androidx.compose.material3.Badge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_friend_requests_badge_description
import org.jetbrains.compose.resources.pluralStringResource

/** How many people wait for my answer: on every step that leads to the friends screen. */
@Composable
fun FriendRequestsBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val description = pluralStringResource(
        Res.plurals.core_designsystem_friend_requests_badge_description,
        count,
        count,
    )

    Badge(
        modifier = modifier.clearAndSetSemantics { contentDescription = description },
        // Not the default red: a request is good news, not an error.
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Text(
            text = count.toString(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@Composable
private fun FriendRequestsBadgePreview() {
    PreviewTheme {
        FriendRequestsBadge(count = 2)
    }
}
