package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDailyTimerRepository
import com.example.ui.AppUsageStat
import com.example.ui.theme.LocalStillPalette

private val SegmentAlphas = floatArrayOf(0.95f, 0.62f, 0.38f, 0.24f, 0.16f)

/**
 * Monochrome circular donut chart anchored to the left edge of the Home screen,
 * intentionally offset off-screen so ~half of the circle emerges from the left margin.
 *
 * Usage segments sweep across the visible right half (-86° to +86°) so every tracked
 * app's share remains readable without disappearing off the clipped left edge, while the
 * subtle full 360° ring preserves the cut-circle silhouette.
 */
@Composable
fun LeftEdgeUsageDonut(
    stats: List<AppUsageStat>,
    totalMillis: Long,
    donutSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    val compactTotal = remember(totalMillis) { AppDailyTimerRepository.formatCompactDuration(totalMillis) }
    val topLabel = remember(stats) {
        stats.firstOrNull()?.label?.lowercase() ?: "no apps"
    }

    val revealProgress by animateFloatAsState(
        targetValue = if (totalMillis > 0L) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "donut_reveal",
    )

    val a11yDescription = if (totalMillis > 0L) {
        "Today's app usage: $compactTotal. Top app $topLabel. Tap for details."
    } else {
        "Today's app usage: 0 minutes. Tap for details."
    }

    Box(
        modifier = modifier
            .offset(x = -(donutSize * 0.48f))
            .size(donutSize)
            .semantics { contentDescription = a11yDescription }
            .clickable(
                role = Role.Button,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            .testTag("home_usage_donut"),
        contentAlignment = Alignment.Center,
    ) {
        val ink = palette.ink
        val trackBg = ink.copy(alpha = 0.09f)
        val hairline = ink.copy(alpha = 0.14f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 18.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.width - inset * 2f) / 2f

            // Full 360° soft donut ring so the cut-circle silhouette is unmistakable
            drawCircle(
                color = trackBg,
                radius = radius,
                center = center,
                style = Stroke(width = strokePx),
            )

            // Crisp hairline outer rim echo matching Home clock precision
            drawCircle(
                color = hairline,
                radius = radius + strokePx / 2f + 3.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            if (totalMillis > 0L && stats.isNotEmpty() && revealProgress > 0.01f) {
                val visibleSpan = 172f // -86° (near 12 o'clock) clockwise to +86° (near 6 o'clock)
                val gapDegrees = if (stats.size > 1) 2.5f else 0f
                val totalGap = gapDegrees * (stats.size - 1)
                val usableSpan = (visibleSpan - totalGap).coerceAtLeast(30f) * revealProgress

                var startAngle = -86f
                stats.take(5).forEachIndexed { index, item ->
                    val share = (item.millis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
                    val sweep = (usableSpan * share).coerceAtLeast(if (share > 0.01f) 3f else 0f)
                    if (sweep > 0.5f) {
                        drawArc(
                            color = ink.copy(alpha = SegmentAlphas[index.coerceAtMost(SegmentAlphas.lastIndex)]),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                        )
                    }
                    startAngle += sweep + gapDegrees
                }
            }
        }

        // Concise readout positioned cleanly inside the visible right hollow center
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = donutSize * 0.54f, end = 28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = "TODAY",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                ),
                color = palette.inkSubtle,
                maxLines = 1,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = compactTotal,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (compactTotal.length > 4) 17.sp else 22.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = if (totalMillis > 0L) palette.ink else palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = topLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 10.sp,
                ),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Minimal monochrome bottom sheet opened on tapping the left-edge usage donut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageStatsSheet(
    stats: List<AppUsageStat>,
    totalMillis: Long,
    onDismiss: () -> Unit,
) {
    val palette = LocalStillPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.ink,
        scrimColor = palette.background.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .testTag("usage_stats_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "TODAY",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.8.sp,
                    ),
                    color = palette.inkMuted,
                )
                Text(
                    text = AppDailyTimerRepository.formatCompactDuration(totalMillis),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    color = palette.ink,
                )
            }

            Spacer(Modifier.height(16.dp))

            if (stats.isEmpty() || totalMillis <= 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "no tracked app time yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSubtle,
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(stats, key = { _, item -> item.packageName }) { index, item ->
                        val fraction = (item.millis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
                        val segmentColor = palette.ink.copy(
                            alpha = SegmentAlphas[index.coerceAtMost(SegmentAlphas.lastIndex)],
                        )
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(segmentColor),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = AppDailyTimerRepository.formatDuration(item.millis),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.inkMuted,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(palette.ink.copy(alpha = 0.08f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(2.dp)
                                        .background(segmentColor),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
