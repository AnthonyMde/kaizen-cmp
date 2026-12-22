package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_avatar_grid_author
import kaizen.composeapp.generated.resources.core_designsystem_avatar_grid_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The index is the one of [avatars], stored in the profile. */
@Composable
fun AvatarGrid(
    selectedIndex: Int,
    onAvatarClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(Res.string.core_designsystem_avatar_grid_title),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(Res.string.core_designsystem_avatar_grid_author, "pikisuperstar"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall,
        )
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            avatars.forEachIndexed { index, avatar ->
                AvatarChoice(
                    avatar = avatar,
                    isSelected = index == selectedIndex,
                    isEnabled = isEnabled,
                    onClick = { onAvatarClick(index) },
                )
            }
        }
    }
}

@Composable
private fun AvatarChoice(
    avatar: Avatar,
    isSelected: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .selectable(
                selected = isSelected,
                enabled = isEnabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    ) {
        Image(
            painter = painterResource(avatar.image),
            contentDescription = stringResource(avatar.description),
        )
        if (!isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)),
            )
        }
    }
}

@Preview
@Composable
private fun AvatarGridPreview() {
    PreviewTheme {
        AvatarGrid(selectedIndex = 2, onAvatarClick = {})
    }
}
