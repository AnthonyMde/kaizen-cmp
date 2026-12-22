package com.makapp.kaizen.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme

@Composable
fun FormErrorText(
    message: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    // No `maxLines`: a cut error would hide what to fix.
    Text(
        text = message,
        modifier = modifier,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = textAlign,
    )
}

@Preview
@Composable
private fun FormErrorTextPreview() {
    PreviewTheme {
        FormErrorText(message = "Username must not be empty.")
    }
}
