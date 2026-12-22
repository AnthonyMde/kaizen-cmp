package com.makapp.kaizen.feature.account.ui.account

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import org.koin.mp.KoinPlatform

// A KMP library has no BuildConfig: the version is read from the installed package instead.
internal actual val appVersion: String
    get() {
        val context = KoinPlatform.getKoin().get<Context>()
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }
        val isDebuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val buildType = if (isDebuggable) "(d)" else ""

        return "v${packageInfo.versionName} - $versionCode$buildType"
    }
