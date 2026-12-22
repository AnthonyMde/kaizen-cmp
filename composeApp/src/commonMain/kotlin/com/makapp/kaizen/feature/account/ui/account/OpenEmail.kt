package com.makapp.kaizen.feature.account.ui.account

import androidx.compose.ui.platform.UriHandler

internal const val CONTACT_EMAIL = "contact@makapp.io"

/** Starts an email to [address], or calls [onFailure] when nothing on the device can write it. */
internal expect fun openEmail(uriHandler: UriHandler, address: String, onFailure: () -> Unit)
