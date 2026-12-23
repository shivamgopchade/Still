package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockFormat
import com.example.data.model.InstalledApp
import com.example.ui.StillUiState
import com.example.ui.theme.LocalStillPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Screen 1 of 2:
 * - 12:00 PM – 11:59 PM: Pure OLED black background (#000000)
 * - 12:00 AM – 11:59 AM: Dark charcoal gray background (#181818)
 * - Big centered 12-hour circular clock at top center; tap clock to toggle seconds
 * - 4 configurable apps stacked vertically (~22% up from bottom) on the right edge
 * - Zero top switch chip and zero bottom page bars for pure minimalism
 */
@Composable
fun HomeScreen(
    uiState: StillUiState,
    onToggleClockSeconds: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    val showSeconds = uiState.showClockSeconds
    val basePattern = if (uiState.preferences.clockFormat == ClockFormat.H24) "HH:mm" else "h:mm"
    val fullPattern = "$basePattern:ss"
    val nowSec = uiState.nowMillis / 1000L

    val timeBaseStr = remember(nowSec, basePattern) {
        SimpleDateFormat(basePattern, Locale.getDefault()).format(Date(uiState.nowMillis))
    }
    val secondsStr = remember(nowSec) {
        SimpleDateFormat(":ss", Locale.getDefault()).format(Date(uiState.nowMillis))
    }
    val timeStr = remember(nowSec, fullPattern, showSeconds) {
        if (showSeconds) "$timeBaseStr$secondsStr" else timeBaseStr
    }
    val dateStr = remember(uiState.nowMillis / 60000L) {
        SimpleDateFormat("EEE · MMM d", Locale.getDefault()).format(Date(uiState.nowMillis)).uppercase()
    }

    val hourFraction = uiState.hourHand12Fraction
    val homeApps = uiState.pinnedHomeApps

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize(),
            ) {
                val dialSize = minOf(maxWidth - 16.dp, maxHeight * 0.48f, 300.dp).coerceAtLeast(220.dp)
                val bottomGap = maxHeight * 0.22f

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(44.dp))

                    // Big centered 12-hour circular clock; tap to toggle seconds with smooth transition
                    Box(
                        modifier = Modifier
                            .size(dialSize)
                            .semantics {
                                contentDescription = "Clock $timeStr. Tap to ${if (showSeconds) "hide" else "show"} seconds."
                            }
                            .clickable(
                                role = Role.Button,
                                interactionSource = null,
                                indication = null,
                                onClick = onToggleClockSeconds,
                            )
                            .testTag("home_cycle_clock"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val ringColor = palette.ink
                        val trackColor = palette.ink.copy(alpha = 0.14f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 4.dp.toPx()
                            val trackPx = 1.dp.toPx()
                            val inset = strokePx + 7.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val topLeft = Offset(inset, inset)
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = (size.width - inset * 2f) / 2f

                            // Subtle hairline 12-hour reference track
                            drawCircle(
                                color = trackColor,
                                radius = radius,
                                center = center,
                                style = Stroke(width = trackPx),
                            )

                            // Minimal cardinal ticks (12, 3, 6, 9)
                            for (i in 0 until 4) {
                                val angleRad = (i * 90.0 - 90.0) * PI / 180.0
                                val innerR = radius - 12.dp.toPx()
                                val outerR = radius - 6.dp.toPx()
                                drawLine(
                                    color = trackColor.copy(alpha = 0.4f),
                                    start = Offset(
                                        center.x + (innerR * cos(angleRad)).toFloat(),
                                        center.y + (innerR * sin(angleRad)).toFloat(),
                                    ),
                                    end = Offset(
                                        center.x + (outerR * cos(angleRad)).toFloat(),
                                        center.y + (outerR * sin(angleRad)).toFloat(),
                                    ),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }

                            // Whole line + dot move clockwise from 12 o'clock (top) for 12 AM & 12 PM
                            val sweep = (360f * hourFraction.coerceIn(0f, 1f))
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }

                            val dotAngleRad = (-90f + sweep) * PI / 180.0
                            val dotCenter = Offset(
                                center.x + (radius * cos(dotAngleRad)).toFloat(),
                                center.y + (radius * sin(dotAngleRad)).toFloat(),
                            )
                            drawCircle(
                                color = ringColor,
                                radius = 5.5.dp.toPx(),
                                center = dotCenter,
                            )
                        }

                        // Current time & weekday/date centered inside the circle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            val targetFontSize = when {
                                showSeconds && dialSize >= 260.dp -> 38f
                                showSeconds -> 32f
                                dialSize >= 260.dp -> 56f
                                else -> 46f
                            }
                            val animatedFontSize by animateFloatAsState(
                                targetValue = targetFontSize,
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                                label = "clock_font_size",
                            )
                            val animatedLetterSpacing by animateFloatAsState(
                                targetValue = if (showSeconds) -1.0f else -1.8f,
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                                label = "clock_letter_spacing",
                            )
                            val clockStyle = MaterialTheme.typography.displayLarge.copy(
                                fontSize = animatedFontSize.sp,
                                lineHeight = (animatedFontSize * 1.06f).sp,
                                letterSpacing = animatedLetterSpacing.sp,
                                fontFeatureSettings = "tnum",
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.testTag("home_clock"),
                            ) {
                                Text(
                                    text = timeBaseStr,
                                    style = clockStyle,
                                    color = palette.ink,
                                    maxLines = 1,
                                )
                                AnimatedVisibility(
                                    visible = showSeconds,
                                    enter = fadeIn(
                                        animationSpec = tween(durationMillis = 260, delayMillis = 60, easing = FastOutSlowInEasing),
                                    ) + expandHorizontally(
                                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                                        expandFrom = Alignment.Start,
                                    ),
                                    exit = fadeOut(
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    ) + shrinkHorizontally(
                                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                        shrinkTowards = Alignment.Start,
                                    ),
                                ) {
                                    Text(
                                        text = secondsStr,
                                        style = clockStyle,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.inkMuted,
                                letterSpacing = 1.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // 4 recommended/configured apps stacked vertically (~22% up from bottom)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_vertical_apps_dock"),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        homeApps.forEach { app ->
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) { onLaunchApp(app) }
                                    .padding(horizontal = 4.dp, vertical = 10.dp)
                                    .testTag("home_dock_app_${app.packageName}"),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.ink,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(bottomGap))
                }
            }
        }
    }
}
