package com.makapp.kaizen.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme

@Composable
fun PlaceholderText(
    text: String,
    modifier: Modifier = Modifier,
) {
    // No `maxLines`: the examples of the create challenge form are whole sentences.
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
    )
}

@Preview
@Composable
private fun PlaceholderTextPreview() {
    PreviewTheme {
        PlaceholderText(text = "@username")
    }
}
