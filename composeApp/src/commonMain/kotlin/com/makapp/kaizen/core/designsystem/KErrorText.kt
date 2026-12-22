package com.makapp.kaizen.core.designsystem

import com.makapp.kaizen.core.common.CommonError
import com.makapp.kaizen.core.common.KError
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.core_designsystem_offline_action
import kaizen.composeapp.generated.resources.core_designsystem_unknown_error

/** The text of an error a converter has nothing more precise to say about. */
fun KError.toUiText(): UiText = when (this) {
    // Not the banner's own text: the message of a failed action shows over that banner.
    CommonError.NetworkUnreachable -> UiText.Resource(Res.string.core_designsystem_offline_action)
    else -> UiText.Resource(Res.string.core_designsystem_unknown_error)
}
