package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStillPalette

/**
 * Reusable slidable pill chip switching between Still and Samsung One UI Home.
 */
@Composable
fun SlidingDefaultHomeChip(
    isStillSelected: Boolean,
    onSelectStill: () -> Unit,
    onSelectOneUi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    val pillShape = RoundedCornerShape(50)
    val trackWidth = 172.dp
    val trackHeight = 40.dp
    val innerPad = 3.dp
    val thumbWidth = (trackWidth - innerPad * 2) / 2
    val density = LocalDensity.current
    val maxOffsetPx = with(density) { thumbWidth.toPx() }

    var dragDeltaPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableFloatStateOf(0f) }

    val baseOffsetPx = if (isStillSelected) 0f else maxOffsetPx
    val liveOffsetDp = with(density) {
        (baseOffsetPx + dragDeltaPx).coerceIn(0f, maxOffsetPx).toDp()
    }

    val targetOffset = if (isStillSelected) 0.dp else thumbWidth
    val animatedOffset by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sliding_chip_offset",
    )
    val thumbOffset = if (isDragging > 0f) liveOffsetDp else animatedOffset

    val stillTextColor by animateColorAsState(
        targetValue = if (isStillSelected) palette.invertedInk else palette.inkMuted,
        label = "still_label_color",
    )
    val oneUiTextColor by animateColorAsState(
        targetValue = if (!isStillSelected) palette.invertedInk else palette.inkMuted,
        label = "oneui_label_color",
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .pointerInput(isStillSelected) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragDeltaPx = 0f
                        isDragging = 1f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragDeltaPx += dragAmount
                    },
                    onDragEnd = {
                        val threshold = maxOffsetPx * 0.3f
                        when {
                            isStillSelected && dragDeltaPx > threshold -> onSelectOneUi()
                            !isStillSelected && dragDeltaPx < -threshold -> onSelectStill()
                        }
                        dragDeltaPx = 0f
                        isDragging = 0f
                    },
                    onDragCancel = {
                        dragDeltaPx = 0f
                        isDragging = 0f
                    },
                )
            }
            .testTag("sliding_default_home_chip"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(pillShape)
                .background(palette.background)
                .border(BorderStroke(1.dp, palette.hairlineStrong), pillShape)
                .padding(innerPad),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(thumbWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(palette.invertedBg),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable(role = Role.RadioButton) { onSelectStill() }
                        .testTag("toggle_ui_still"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "STILL",
                        style = MaterialTheme.typography.labelSmall,
                        color = stillTextColor,
                        fontWeight = if (isStillSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable(role = Role.RadioButton) { onSelectOneUi() }
                        .testTag("toggle_ui_oneui"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "DEFAULT",
                        style = MaterialTheme.typography.labelSmall,
                        color = oneUiTextColor,
                        fontWeight = if (!isStillSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
