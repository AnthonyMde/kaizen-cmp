package com.makapp.kaizen.feature.challenge.ui.details

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makapp.kaizen.core.designsystem.UiText
import com.makapp.kaizen.core.designsystem.asString
import com.makapp.kaizen.core.designsystem.component.TrueKaizenMark
import com.makapp.kaizen.core.designsystem.theme.PreviewTheme
import kaizen.composeapp.generated.resources.Res
import kaizen.composeapp.generated.resources.feature_challenge_details_start_date_description
import kaizen.composeapp.generated.resources.ic_broken_heart
import kaizen.composeapp.generated.resources.ic_heart
import kaizen.composeapp.generated.resources.ic_heart_plus
import kaizen.composeapp.generated.resources.ic_outline_cake
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val ARC_START_ANGLE = 150f
private const val ARC_SWEEP_ANGLE = 240f
private const val ARC_ANIMATION_MILLIS = 1_000

@Composable
internal fun ChallengeDashboardCard(
    state: DashboardState,
    onAction: (ChallengeDetailsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_outline_cake),
                    contentDescription = stringResource(
                        Res.string.feature_challenge_details_start_date_description,
                    ),
                )
                Text(
                    text = state.startDate,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.lives != null) {
                LivesCounter(state = state.lives, onClick = { onAction(ChallengeDetailsAction.LivesClicked) })
            } else {
                TrueKaizenMark()
            }
        }
        DayArc(
            dayNumber = state.dayNumber,
            dayUnit = state.dayUnit.asString(),
            progress = state.yearProgress,
        )
        Button(
            onClick = { onAction(ChallengeDetailsAction.StatusClicked) },
            enabled = state.isStatusClickable,
            colors = getStatusButtonColors(isMuted = state.isStatusMuted),
        ) {
            Text(
                text = state.statusLabel.asString(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.isStatusClickable) {
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
            }
        }
        if (state.pauseNotice != null) {
            Text(
                text = state.pauseNotice.asString(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

// A chip which opens nothing still says the status: Material's disabled colors would hide it.
@Composable
private fun getStatusButtonColors(isMuted: Boolean): ButtonColors {
    val containerColor = if (isMuted) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val contentColor = if (isMuted) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onTertiary
    }

    return ButtonDefaults.buttonColors(
        containerColor = containerColor,
        contentColor = contentColor,
        disabledContainerColor = containerColor,
        disabledContentColor = contentColor,
    )
}

@Composable
private fun LivesCounter(
    state: LivesState,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(28.dp),
            enabled = state.isClickable,
        ) {
            Icon(
                painter = painterResource(
                    when (state.icon) {
                        LivesIcon.Heart -> Res.drawable.ic_heart
                        LivesIcon.HeartPlus -> Res.drawable.ic_heart_plus
                        LivesIcon.BrokenHeart -> Res.drawable.ic_broken_heart
                    },
                ),
                contentDescription = state.description.asString(),
                modifier = Modifier.fillMaxSize(),
                // Not the button's content color: a disabled button would gray the heart.
                tint = MaterialTheme.colorScheme.error,
            )
        }
        if (state.count != null) {
            Text(
                text = state.count,
                // Already said, with its meaning, by the heart above.
                modifier = Modifier.clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DayArc(
    dayNumber: Int,
    dayUnit: String,
    progress: Float,
) {
    // Starts at zero and grows on the first frame.
    var isGrown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isGrown = true }

    val shownDay by animateIntAsState(
        targetValue = if (isGrown) dayNumber else 0,
        animationSpec = tween(ARC_ANIMATION_MILLIS),
    )
    val sweepAngle by animateFloatAsState(
        targetValue = if (isGrown) progress * ARC_SWEEP_ANGLE else 0f,
        animationSpec = tween(ARC_ANIMATION_MILLIS),
    )
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val progressColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .size(175.dp)
            .drawBehind {
                drawDayArc(color = trackColor, sweepAngle = ARC_SWEEP_ANGLE)
                drawDayArc(color = progressColor, sweepAngle = sweepAngle)
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = shownDay.toString(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = dayUnit,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private fun DrawScope.drawDayArc(color: Color, sweepAngle: Float) {
    drawArc(
        color = color,
        startAngle = ARC_START_ANGLE,
        sweepAngle = sweepAngle,
        useCenter = false,
        // The arc is open at the bottom: lowered, it looks centered.
        topLeft = Offset(x = 0f, y = 7.dp.toPx()),
        size = size,
        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
    )
}

@Preview
@Composable
private fun ChallengeDashboardCardPreview() {
    PreviewTheme {
        ChallengeDashboardCard(
            state = DashboardState(
                startDate = "12/03/2026",
                dayNumber = 45,
                dayUnit = UiText.Raw("days"),
                yearProgress = 0.12f,
                lives = LivesState(
                    icon = LivesIcon.HeartPlus,
                    count = "2/3",
                    description = UiText.Raw("Remaining lives: 2 of 3. Lives can be added."),
                    isClickable = true,
                ),
                statusLabel = UiText.Raw("Ongoing"),
                isStatusMuted = false,
                isStatusClickable = true,
                pauseNotice = UiText.Raw("Paused from tomorrow."),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun ChallengeDashboardCardTrueKaizenPreview() {
    PreviewTheme {
        ChallengeDashboardCard(
            state = DashboardState(
                startDate = "17/08/2026",
                dayNumber = 128,
                dayUnit = UiText.Raw("days"),
                yearProgress = 0.35f,
                lives = null,
                statusLabel = UiText.Raw("Ongoing"),
                isStatusMuted = false,
                isStatusClickable = false,
                pauseNotice = null,
            ),
            onAction = {},
        )
    }
}
