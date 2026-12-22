package com.makapp.kaizen.feature.account.ui.account

import kotlin.experimental.ExperimentalNativeApi
import platform.Foundation.NSBundle

@OptIn(ExperimentalNativeApi::class)
internal actual val appVersion: String
    get() {
        val infos = NSBundle.mainBundle.infoDictionary
        val version = infos?.get("CFBundleShortVersionString") as? String ?: "Unknown"
        val build = infos?.get("CFBundleVersion") as? String ?: "Unknown"
        val buildType = if (Platform.isDebugBinary) "(d)" else ""

        return "v$version-$build$buildType"
    }
