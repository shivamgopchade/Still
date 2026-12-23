package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.MindfulLaunchRequest
import com.example.ui.theme.LocalStillPalette

enum class StillTab(val route: String, val label: String, val testTag: String) {
    HOME("home", "HOME", "nav_home"),
    APPS("apps", "APPS", "nav_apps"),
    FOCUS("focus", "FOCUS", "nav_focus"),
    FILTER("filter", "FILTER", "nav_filter"),
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier, strong: Boolean = false) {
    val palette = LocalStillPalette.current
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = if (strong) palette.hairlineStrong else palette.hairline,
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
) {
    val palette = LocalStillPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailingText != null) {
            Text(
                text = trailingText.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSubtle,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun OutlinedMonoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = LocalStillPalette.current
    val bg = if (selected) palette.invertedBg else palette.background
    val fg = if (selected) palette.invertedInk else palette.ink
    val borderColor = when {
        !enabled -> palette.hairline
        selected -> palette.invertedBg
        else -> palette.hairlineStrong
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(bg)
            .border(BorderStroke(1.dp, borderColor))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) fg else palette.inkSubtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun InvertedMonoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalStillPalette.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(if (enabled) palette.invertedBg else palette.surfaceElevated)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) palette.invertedInk else palette.inkSubtle,
            maxLines = 1,
        )
    }
}

@Composable
fun MonoToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
        }
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(30.dp)
                .background(if (checked) palette.invertedBg else palette.background)
                .border(1.dp, if (checked) palette.invertedBg else palette.hairlineStrong),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) palette.invertedInk else palette.inkMuted,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
fun StillBottomNav(
    currentRoute: String?,
    onSelectTab: (StillTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            HairlineDivider(strong = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StillTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag(tab.testTag)
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.ink else palette.inkSubtle,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            letterSpacing = 1.4.sp,
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 24.dp else 0.dp)
                                .height(1.5.dp)
                                .background(palette.ink),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MindfulPauseOverlay(
    request: MindfulLaunchRequest?,
    onCancel: () -> Unit,
    onOpenAnyway: () -> Unit,
) {
    val palette = LocalStillPalette.current
    AnimatedVisibility(
        visible = request != null,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        if (request != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.97f))
                    .clickable(enabled = true, onClick = {}),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "MINDFUL PAUSE",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = "${request.remainingSeconds}",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.ink,
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Take a breath before opening ${request.app.displayLabel}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkMuted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Is this intentional right now?",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSubtle,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(36.dp))
                    InvertedMonoButton(
                        text = "RETURN TO STILL",
                        onClick = onCancel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mindful_cancel_button"),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedMonoButton(
                        text = "OPEN ANYWAY",
                        onClick = onOpenAnyway,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mindful_proceed_button"),
                    )
                }
            }
        }
    }
}
