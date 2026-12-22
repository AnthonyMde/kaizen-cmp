package com.makapp.kaizen.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable

// TODO(open decision: Kaizen charter): light only, whatever the system theme.
@Composable
fun KaizenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        content = content,
    )
}

@Composable
fun PreviewTheme(content: @Composable () -> Unit) {
    KaizenTheme {
        Surface(content = content)
    }
}
