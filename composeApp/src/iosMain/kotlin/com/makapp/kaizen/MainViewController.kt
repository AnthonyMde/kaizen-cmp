package com.makapp.kaizen

import androidx.compose.ui.window.ComposeUIViewController
import com.makapp.kaizen.app.App
import com.makapp.kaizen.app.di.initKoin
import kotlin.experimental.ExperimentalNativeApi
import org.koin.mp.KoinPlatform

@OptIn(ExperimentalNativeApi::class)
@Suppress("unused", "FunctionName")
fun MainViewController() = ComposeUIViewController(
    configure = {
        // iOS can drop the scene of an app in the background and build it again in the same process,
        // where a second `startKoin` throws.
        if (KoinPlatform.getKoinOrNull() == null) initKoin()
    }
) {
    App(isDebugBuild = Platform.isDebugBinary)
}
