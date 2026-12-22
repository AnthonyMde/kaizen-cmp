package com.makapp.kaizen

import androidx.compose.ui.window.ComposeUIViewController
import com.makapp.kaizen.app.App
import com.makapp.kaizen.app.di.initKoin
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
@Suppress("unused", "FunctionName")
fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin()
    }
) {
    App(isDebugBuild = Platform.isDebugBinary)
}
