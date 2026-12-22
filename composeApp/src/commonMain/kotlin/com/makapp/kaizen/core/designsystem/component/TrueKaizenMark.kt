package com.makapp.kaizen.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_true_kaizen_mark_description
import kaizen.composeapp.generated.resources.landscape_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Marks a challenge that never had a life, wherever it is shown. No word and no legend, on purpose:
 * naming it "true kaizen" would call the other one a false one.
 */
@Composable
fun TrueKaizenMark(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Icon(
        painter = painterResource(Res.drawable.landscape_icon),
        contentDescription = stringResource(
            Res.string.core_designsystem_true_kaizen_mark_description,
        ),
        modifier = modifier.size(24.dp),
        tint = color,
    )
}

@Preview
@Composable
private fun TrueKaizenMarkPreview() {
    PreviewTheme {
        TrueKaizenMark()
    }
}
