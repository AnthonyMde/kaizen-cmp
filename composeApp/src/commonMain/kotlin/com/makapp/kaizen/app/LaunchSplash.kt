package com.makapp.kaizen.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.splash_logo
import org.jetbrains.compose.resources.painterResource

// Repeats iOS's `LaunchScreen.storyboard`, which the system removes at the first frame: another
// color or size would show as a jump. On Android the native splash stays over it.
@Composable
internal fun LaunchSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.splash_logo),
            contentDescription = null,
            modifier = Modifier.height(128.dp),
        )
    }
}

@Preview
@Composable
private fun LaunchSplashPreview() {
    PreviewTheme {
        LaunchSplash()
    }
}
