package com.makapp.kaizen.core.designsystem

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/** Closes the keyboard of a form: iOS has no key for it. */
@Composable
fun Modifier.clearFocusOnTap(): Modifier {
    val focusManager = LocalFocusManager.current

    return pointerInput(focusManager) {
        detectTapGestures { focusManager.clearFocus() }
    }
}
