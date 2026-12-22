package com.makapp.kaizen.core.designsystem

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.input.PlatformImeOptions
import platform.UIKit.UITextContentTypeNewPassword
import platform.UIKit.UITextContentTypeUsername

@OptIn(ExperimentalComposeUiApi::class)
internal actual val accountEmailImeOptions: PlatformImeOptions? =
    PlatformImeOptions { textContentType(UITextContentTypeUsername) }

@OptIn(ExperimentalComposeUiApi::class)
internal actual val newPasswordImeOptions: PlatformImeOptions? =
    PlatformImeOptions { textContentType(UITextContentTypeNewPassword) }
