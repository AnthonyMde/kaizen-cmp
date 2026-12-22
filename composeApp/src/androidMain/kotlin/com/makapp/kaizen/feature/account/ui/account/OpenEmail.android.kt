package com.makapp.kaizen.feature.account.ui.account

import androidx.compose.ui.platform.UriHandler

internal actual fun openEmail(uriHandler: UriHandler, address: String, onFailure: () -> Unit) {
    try {
        uriHandler.openUri("mailto:$address")
    } catch (_: IllegalArgumentException) {
        onFailure()
    }
}
