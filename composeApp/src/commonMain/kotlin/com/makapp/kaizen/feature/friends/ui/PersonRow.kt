package com.makapp.kaizen.feature.friends.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.component.avatars
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_friends_request_accept_button
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val PersonRowShape = RoundedCornerShape(16.dp)
internal val PersonRowMinHeight = 76.dp

@Composable
internal fun PersonRow(
    label: String,
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    detail: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    end: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = containerColor, shape = PersonRowShape)
            .heightIn(min = PersonRowMinHeight)
            .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(avatars[avatarIndex].image),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            // Weighted in a `FlowRow`, the name is owed its longest word: the buttons go under it
            // rather than break that word, as at a large font scale.
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = end,
            )
        }
    }
}

@Composable
internal fun AcceptButton(
    isLoading: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = isEnabled,
        // Material's own label and border are too pale on a row: the button reads as disabled.
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isEnabled) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Kept under the spinner: without its width, the other button would move under the finger.
            Text(
                text = stringResource(Res.string.feature_friends_request_accept_button),
                modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (isLoading) RowSpinner()
        }
    }
}

@Composable
internal fun RowSpinner(modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(20.dp),
        strokeWidth = 2.dp,
    )
}

@Preview
@Composable
private fun PersonRowPreview() {
    PreviewTheme {
        PersonRow(label = "Hugo", avatarIndex = 4) {
            AcceptButton(isLoading = false, isEnabled = true, onClick = {})
        }
    }
}

@Preview
@Composable
private fun PersonRowLoadingPreview() {
    PreviewTheme {
        PersonRow(label = "Hugo", avatarIndex = 4) {
            AcceptButton(isLoading = true, isEnabled = false, onClick = {})
        }
    }
}
