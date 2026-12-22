package com.makapp.kaizen.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Text resolved where it is displayed: a `String` kept in a ViewModel would stay in the old
 * language after a locale change.
 */
@Immutable
sealed interface UiText {

    data class Resource(
        val res: StringResource,
        val args: ImmutableList<Any> = persistentListOf(),
    ) : UiText

    /** [quantity] only picks the plural form: pass it in [args] too when the text shows it. */
    data class Plural(
        val res: PluralStringResource,
        val quantity: Int,
        val args: ImmutableList<Any> = persistentListOf(),
    ) : UiText

    /** Text with nothing to translate: a username, a challenge title. */
    data class Raw(val value: String) : UiText
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Resource -> stringResource(res, *args.toTypedArray())
    is UiText.Plural -> pluralStringResource(res, quantity, *args.toTypedArray())
    is UiText.Raw -> value
}

/** [asString] outside composition. */
suspend fun UiText.loadString(): String = when (this) {
    is UiText.Resource -> getString(res, *args.toTypedArray())
    is UiText.Plural -> getPluralString(res, quantity, *args.toTypedArray())
    is UiText.Raw -> value
}
