package com.makapp.kaizen.core.designsystem

import androidx.compose.ui.window.DialogProperties

// iOS already keeps a dialog clear of the bars and the keyboard.
internal actual val fullScreenDialogProperties: DialogProperties =
    DialogProperties(usePlatformDefaultWidth = false)
