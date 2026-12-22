package com.makapp.kaizen.core.designsystem

import androidx.compose.ui.window.DialogProperties

// A dialog that fits the system windows is panned up by the keyboard to show its focused field: its
// buttons end up under the keyboard and its title under the status bar.
internal actual val fullScreenDialogProperties: DialogProperties = DialogProperties(
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)
