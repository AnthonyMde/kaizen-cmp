package com.makapp.kaizen

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.makapp.kaizen.app.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        var isFirstScreenShown = false

        installSplashScreen().setKeepOnScreenCondition { !isFirstScreenShown }
        // `light` keeps the icons dark even when the system is dark: the app has a light theme only.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        setContent {
            App(
                isDebugBuild = BuildConfig.DEBUG,
                onFirstScreenShown = { isFirstScreenShown = true },
            )
        }
    }
}
