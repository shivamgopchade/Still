package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/**
 * Full-screen 12-second slow-down & breathing overlay (4s inhale · 2s hold · 6s exhale).
 * Renders layered, flowing white sinusoidal waves rising from the bottom to mid-screen
 * over pure OLED black.
 */
@Composable
fun BreathWaveOverlay(
    durationSeconds: Int = 12,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Hold gently on the breathing screen until the 15s pause completes
    BackHandler(enabled = true) { /* intentionally calm */ }

    var elapsedSeconds by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(durationSeconds) {
        val startNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val elapsed = (nowNanos - startNanos) / 1_000_000_000f
            elapsedSeconds = elapsed.coerceIn(0f, durationSeconds.toFloat())
            if (elapsed >= durationSeconds.toFloat()) {
                onComplete()
                break
            }
        }
    }

    val remainingSeconds = ceil((durationSeconds - elapsedSeconds).coerceAtLeast(0f)).toInt()
    val progress = (elapsedSeconds / durationSeconds.toFloat()).coerceIn(0f, 1f)

    // Smooth wave height fraction from bottom (0.0 = bottom edge, 0.50 = mid-screen)
    val targetWaveHeight = computeWaveHeight(elapsedSeconds)

    val phaseText = when {
        elapsedSeconds < 4f -> "INHALE"
        elapsedSeconds < 6f -> "HOLD"
        else -> "EXHALE"
    }

    val infiniteTransition = rememberInfiniteTransition(label = "wave_flow")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase_primary",
    )
    val wavePhaseSecondary by infiniteTransition.animateFloat(
        initialValue = (2f * PI).toFloat(),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase_secondary",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("breath_wave_overlay"),
    ) {
        // Layered flowing white waves rising from bottom to mid-screen over pure black
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val baseLevelY = h * (1f - targetWaveHeight)

            // Back translucent crest wave
            drawWaveLayer(
                width = w,
                height = h,
                levelY = baseLevelY - 26.dp.toPx(),
                amplitude = 20.dp.toPx(),
                frequency = 1.15f,
                phase = wavePhaseSecondary + 1.1f,
                color = Color.White.copy(alpha = 0.16f),
            )

            // Mid translucent liquid wave
            drawWaveLayer(
                width = w,
                height = h,
                levelY = baseLevelY - 12.dp.toPx(),
                amplitude = 16.dp.toPx(),
                frequency = 1.35f,
                phase = wavePhaseSecondary,
                color = Color.White.copy(alpha = 0.34f),
            )

            // Primary crisp white wave
            drawWaveLayer(
                width = w,
                height = h,
                levelY = baseLevelY,
                amplitude = 14.dp.toPx(),
                frequency = 1.25f,
                phase = wavePhase,
                color = Color.White,
            )
        }

        // Upper black half: calm high-contrast countdown and breath cue
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .widthIn(max = 420.dp)
                .padding(top = 84.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "TAKE A DEEP BREATH",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = Color.White.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = remainingSeconds.toString(),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 68.sp,
                    lineHeight = 72.sp,
                    letterSpacing = (-2.0).sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("breath_wave_countdown"),
            )
            Spacer(Modifier.height(18.dp))
            AnimatedContent(
                targetState = phaseText,
                transitionSpec = {
                    fadeIn(tween(420, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(300, easing = FastOutSlowInEasing))
                },
                label = "breath_phase_label",
            ) { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 3.2.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "slow down · step outside",
                style = MaterialTheme.typography.bodySmall.copy(
                    letterSpacing = 0.6.sp,
                ),
                color = Color.White.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
            )
        }

        // Subtle whisper-thin progress line tucked neatly at the bottom inside the white wave
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp, start = 48.dp, end = 48.dp)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color.Black.copy(alpha = 0.14f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.dp)
                    .background(Color.Black.copy(alpha = 0.72f)),
            )
        }
    }
}

private fun computeWaveHeight(elapsedSeconds: Float): Float {
    // 4s inhale (0.08 -> 0.50), 2s hold (0.50 gentle crest), 6s exhale (0.50 -> 0.08)
    return when {
        elapsedSeconds < 4f -> {
            val t = (elapsedSeconds / 4f).coerceIn(0f, 1f)
            val eased = FastOutSlowInEasing.transform(t)
            0.08f + 0.42f * eased
        }
        elapsedSeconds < 6f -> {
            val t = ((elapsedSeconds - 4f) / 2f).coerceIn(0f, 1f)
            0.50f + 0.02f * sin(t * PI).toFloat()
        }
        else -> {
            val t = ((elapsedSeconds - 6f) / 6f).coerceIn(0f, 1f)
            val eased = FastOutSlowInEasing.transform(t)
            0.50f - 0.42f * eased
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWaveLayer(
    width: Float,
    height: Float,
    levelY: Float,
    amplitude: Float,
    frequency: Float,
    phase: Float,
    color: Color,
) {
    val path = Path()
    val steps = 48
    val stepX = width / steps
    path.moveTo(0f, height)
    for (i in 0..steps) {
        val x = i * stepX
        val normalized = x / width
        val y = levelY + (sin(normalized * frequency * 2f * PI + phase) * amplitude).toFloat()
        if (i == 0) {
            path.lineTo(x, y)
        } else {
            val prevX = (i - 1) * stepX
            val prevNorm = prevX / width
            val prevY = levelY + (sin(prevNorm * frequency * 2f * PI + phase) * amplitude).toFloat()
            val midX = (prevX + x) / 2f
            path.quadraticTo(prevX, prevY, midX, (prevY + y) / 2f)
        }
    }
    path.lineTo(width, height)
    path.close()
    drawPath(path = path, color = color)
}
