package com.makapp.kaizen.feature.account.ui.account

import androidx.compose.ui.platform.UriHandler
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

// Not through [uriHandler]: on iOS it drops the answer of the system, and never fails.
internal actual fun openEmail(uriHandler: UriHandler, address: String, onFailure: () -> Unit) {
    val url = NSURL.URLWithString("mailto:$address") ?: return onFailure()

    UIApplication.sharedApplication.openURL(
        url = url,
        options = emptyMap<Any?, Any>(),
        completionHandler = { isOpened -> if (!isOpened) onFailure() },
    )
}
