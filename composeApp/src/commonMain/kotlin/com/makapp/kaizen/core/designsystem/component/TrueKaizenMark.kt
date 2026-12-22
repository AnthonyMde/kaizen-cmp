package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_true_kaizen_mark
import org.jetbrains.compose.resources.stringResource

/** Marks a challenge that never had a life, wherever it is shown. */
@Composable
fun TrueKaizenMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = stringResource(Res.string.core_designsystem_true_kaizen_mark),
        modifier = modifier
            .border(1.dp, color, CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Preview
@Composable
private fun TrueKaizenMarkPreview() {
    PreviewTheme {
        TrueKaizenMark()
    }
}
