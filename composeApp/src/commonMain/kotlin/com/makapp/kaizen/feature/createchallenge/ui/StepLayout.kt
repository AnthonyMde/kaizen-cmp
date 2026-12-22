package com.makapp.kaizen.feature.createchallenge.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.clearFocusOnTap
import com.makapp.kaizen.core.designsystem.component.BackTopBar
import com.makapp.kaizen.core.designsystem.component.LoadingButton
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme

/** @param banner sits between the top bar and the form, and does not scroll. */
@Composable
internal fun StepLayout(
    title: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    isButtonEnabled: Boolean = true,
    isSubmitting: Boolean = false,
    scrollState: ScrollState = rememberScrollState(),
    banner: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .clearFocusOnTap(),
    ) {
        BackTopBar(title = title, onBackClick = onBackClick)
        banner()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                )
                .verticalScroll(scrollState)
                .padding(start = 24.dp, top = 8.dp, end = 24.dp, bottom = 24.dp),
        ) {
            content()
            // Keeps the button at the bottom of the screen, and below a content that scrolls.
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(24.dp))
            LoadingButton(
                label = buttonLabel,
                onClick = {
                    keyboard?.hide()
                    onButtonClick()
                },
                isLoading = isSubmitting,
                modifier = Modifier.fillMaxWidth(),
                isEnabled = isButtonEnabled,
            )
        }
    }
}

@Preview
@Composable
private fun StepLayoutPreview() {
    PreviewTheme {
        StepLayout(
            title = "Commitment",
            buttonLabel = "Done",
            onButtonClick = {},
            onBackClick = {},
        ) {
            StepTextForm(
                info = "Kaizen is a 365-day adventure.",
                placeholder = "I must read at least one page each day.",
                field = TextFieldState(),
            )
        }
    }
}
