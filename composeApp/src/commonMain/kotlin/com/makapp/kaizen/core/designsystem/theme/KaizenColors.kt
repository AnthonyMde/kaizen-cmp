package com.makapp.kaizen.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF855318),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCBE),
    onPrimaryContainer = Color(0xFF2C1600),
    secondary = Color(0xFF725A42),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCBE),
    onSecondaryContainer = Color(0xFF291806),
    tertiary = Color(0xFF58633A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE8B4),
    onTertiaryContainer = Color(0xFF161E01),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF211A14),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF211A14),
    surfaceVariant = Color(0xFFF2DFD1),
    onSurfaceVariant = Color(0xFF51453A),
    outline = Color(0xFF837468),
    outlineVariant = Color(0xFFD5C3B5),
    scrim = Color(0xFF000000),
    inverseSurface = Color(0xFF372F28),
    inverseOnSurface = Color(0xFFFDEEE3),
    inversePrimary = Color(0xFFFDB975),
    surfaceDim = Color(0xFFE6D7CD),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1E7),
    surfaceContainer = Color(0xFFFAEBE0),
    surfaceContainerHigh = Color(0xFFF4E5DB),
    surfaceContainerHighest = Color(0xFFEFE0D5),
)

/** The colors Material 3 has no role for. */
@Immutable
data class CustomColors(
    val challengeCardContainerTodo: Color,
    val onChallengeCardContainerTodo: Color,
    val challengeCardContainerDone: Color,
    val onChallengeCardContainerDone: Color,
    val failedChallengeText: Color,
    val failedStamp: Color,
)

private val LightCustomColors = CustomColors(
    challengeCardContainerTodo = Color(0xFFFFDAD6),
    onChallengeCardContainerTodo = Color(0xFF410002),
    challengeCardContainerDone = Color(0xFFDCE8B4),
    onChallengeCardContainerDone = Color(0xFF161E01),
    failedChallengeText = Color(0xFF888888),
    failedStamp = Color(0xFFFF8000),
)

@Suppress("UnusedReceiverParameter")
val MaterialTheme.customColors: CustomColors
    // Composable for the dark theme to come: call sites will not change.
    @Composable
    @ReadOnlyComposable
    get() = LightCustomColors
