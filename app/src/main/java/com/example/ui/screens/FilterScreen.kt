package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTextCase
import com.example.data.model.ClockFormat
import com.example.data.model.FilterPreset
import com.example.data.model.ThemePolarity
import com.example.ui.StillUiState
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MonoToggleRow
import com.example.ui.components.OutlinedMonoButton
import com.example.ui.components.SectionLabel
import com.example.ui.theme.CalibrationAmber
import com.example.ui.theme.CalibrationBlue
import com.example.ui.theme.CalibrationCyan
import com.example.ui.theme.CalibrationGreen
import com.example.ui.theme.CalibrationRed
import com.example.ui.theme.CalibrationViolet
import com.example.ui.theme.LocalStillPalette
import kotlin.math.roundToInt

@Composable
fun FilterScreen(
    uiState: StillUiState,
    onToggleFilterEnabled: () -> Unit,
    onSelectPreset: (FilterPreset) -> Unit,
    onChangeDesaturation: (Float) -> Unit,
    onChangeContrast: (Float) -> Unit,
    onChangeBrightness: (Float) -> Unit,
    onChangeWarmTint: (Float) -> Unit,
    onChangeCoolTint: (Float) -> Unit,
    onToggleGrain: () -> Unit,
    onSetPolarity: (ThemePolarity) -> Unit,
    onSetClockFormat: (ClockFormat) -> Unit,
    onSetAppTextCase: (AppTextCase) -> Unit,
    onSetMindfulDelay: (Int) -> Unit,
    onToggleBatteryLine: () -> Unit,
    onToggleAutoLaunchSingle: () -> Unit,
    onToggleSpectrumPreview: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onToggleSystemGrayscale: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalStillPalette.current
    val filter = uiState.preferences.filter
    val effective = uiState.effectiveFilter
    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "FILTER",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink,
                )
                Text(
                    text = if (effective.enabled) "${(effective.desaturation * 100).roundToInt()}% MONO" else "COLOR",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkMuted,
                )
            }

            Spacer(Modifier.height(16.dp))

            // Master monochrome filter toggle
            MonoToggleRow(
                title = "Custom monochrome filter",
                subtitle = "Drains all color and dims contrast across Still",
                checked = filter.enabled,
                onToggle = onToggleFilterEnabled,
                modifier = Modifier.testTag("master_filter_toggle"),
            )

            // Live calibration spectrum strip (proves filter works visibly in real time)
            if (uiState.preferences.showSpectrumPreview) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(1.dp, palette.hairlineStrong))
                        .padding(12.dp),
                ) {
                    SectionLabel(
                        text = "COLOR-DRAIN CALIBRATION",
                        trailingText = if (effective.enabled) effective.preset.displayName else "BYPASSED",
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp),
                    ) {
                        val swatches = listOf(
                            CalibrationRed,
                            CalibrationAmber,
                            CalibrationGreen,
                            CalibrationCyan,
                            CalibrationBlue,
                            CalibrationViolet,
                        )
                        swatches.forEach { swatch ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .background(swatch),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "When monochrome is active at 100%, this spectrum renders strictly in neutral luminance steps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSubtle,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel(text = "MONOCHROME PRESETS")
            Spacer(Modifier.height(8.dp))
            HairlineDivider()

            FilterPreset.entries.forEach { preset ->
                val selected = filter.enabled && filter.preset == preset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(if (selected) palette.surfaceElevated else palette.background)
                        .clickable(role = Role.RadioButton) { onSelectPreset(preset) }
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                        .testTag("preset_${preset.name.lowercase()}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                    Text(
                        text = if (selected) "[●]" else "[ ]",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.ink else palette.inkSubtle,
                    )
                }
                HairlineDivider()
            }

            Spacer(Modifier.height(22.dp))
            SectionLabel(text = "FINE TUNE FILTER")
            Spacer(Modifier.height(10.dp))

            MonoSliderRow(
                label = "Desaturation",
                valueLabel = "${(filter.desaturation * 100).roundToInt()}%",
                value = filter.desaturation,
                valueRange = 0f..1f,
                enabled = filter.enabled,
                onValueChange = onChangeDesaturation,
            )
            MonoSliderRow(
                label = "Contrast",
                valueLabel = "${"%.2f".format(filter.contrast)}x",
                value = filter.contrast,
                valueRange = 0.75f..1.45f,
                enabled = filter.enabled,
                onValueChange = onChangeContrast,
            )
            MonoSliderRow(
                label = "Brightness / Dimmer",
                valueLabel = "${(filter.brightness * 100).roundToInt()}%",
                value = filter.brightness,
                valueRange = 0.55f..1.15f,
                enabled = filter.enabled,
                onValueChange = onChangeBrightness,
            )
            MonoSliderRow(
                label = "Warm Paper Wash",
                valueLabel = "${(filter.warmTint * 100).roundToInt()}%",
                value = filter.warmTint,
                valueRange = 0f..0.25f,
                enabled = filter.enabled,
                onValueChange = onChangeWarmTint,
            )
            MonoSliderRow(
                label = "Cool Slate Wash",
                valueLabel = "${(filter.coolTint * 100).roundToInt()}%",
                value = filter.coolTint,
                valueRange = 0f..0.25f,
                enabled = filter.enabled,
                onValueChange = onChangeCoolTint,
            )

            MonoToggleRow(
                title = "Subtle e-ink grain",
                subtitle = "Delicate matte paper texture to soften screen glare",
                checked = filter.grainEnabled,
                onToggle = onToggleGrain,
            )
            HairlineDivider()
            MonoToggleRow(
                title = "Show calibration strip",
                subtitle = "Preview how colors drain to gray above",
                checked = uiState.preferences.showSpectrumPreview,
                onToggle = onToggleSpectrumPreview,
            )

            Spacer(Modifier.height(26.dp))
            SectionLabel(text = "LAUNCHER & TYPOGRAPHY")
            Spacer(Modifier.height(10.dp))

            // Theme Polarity
            Text("Surface Polarity", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemePolarity.entries.forEach { pol ->
                    OutlinedMonoButton(
                        text = pol.label,
                        selected = uiState.preferences.polarity == pol,
                        onClick = { onSetPolarity(pol) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("polarity_${pol.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Clock Format", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ClockFormat.entries.forEach { fmt ->
                    OutlinedMonoButton(
                        text = fmt.label,
                        selected = uiState.preferences.clockFormat == fmt,
                        onClick = { onSetClockFormat(fmt) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("App List Letter Case", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppTextCase.entries.forEach { tc ->
                    OutlinedMonoButton(
                        text = tc.label,
                        selected = uiState.preferences.appTextCase == tc,
                        onClick = { onSetAppTextCase(tc) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Mindful Launch Delay (Social Apps)", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0 to "OFF", 5 to "5S", 10 to "10S").forEach { (secs, label) ->
                    OutlinedMonoButton(
                        text = label,
                        selected = uiState.preferences.mindfulDelaySeconds == secs,
                        onClick = { onSetMindfulDelay(secs) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            MonoToggleRow(
                title = "Show battery percentage",
                subtitle = "Keep subtle text readout on Home top corner",
                checked = uiState.preferences.showBatteryLine,
                onToggle = onToggleBatteryLine,
            )
            HairlineDivider()
            MonoToggleRow(
                title = "Auto-launch single search match",
                subtitle = "Open immediately when typing narrows to one app",
                checked = uiState.preferences.autoLaunchSingleMatch,
                onToggle = onToggleAutoLaunchSingle,
            )

            Spacer(Modifier.height(26.dp))
            SectionLabel(
                text = "WHOLE-PHONE MONOCHROME",
                trailingText = if (uiState.isSystemGrayscaleEnabled) "ACTIVE" else "OFF",
            )
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, if (uiState.isSystemGrayscaleEnabled) palette.ink else palette.hairlineStrong))
                    .background(palette.surface)
                    .padding(14.dp),
            ) {
                Text(
                    text = if (uiState.hasSystemGrayscalePermission) {
                        "Auto-grayscale permission is active. Still can turn your ENTIRE phone (every app, shade, and lock screen) monochrome instantly and automatically during Focus Modes."
                    } else {
                        "Samsung S22 quick setup:\n1. Tap button below → Vision enhancements → Color correction → Grayscale.\n2. Optional: Enable Color correction shortcut to toggle from your Quick Panel.\n\nFor automatic one-tap whole-phone grayscale inside Still, grant WRITE_SECURE_SETTINGS once from a computer via ADB:"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                if (!uiState.hasSystemGrayscalePermission && uiState.adbGrantCommand.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = uiState.adbGrantCommand,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(BorderStroke(1.dp, palette.hairlineStrong))
                            .background(palette.background)
                            .padding(10.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedMonoButton(
                        text = "COPY ADB COMMAND",
                        onClick = onCopyAdbCommand,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedMonoButton(
                    text = when {
                        uiState.hasSystemGrayscalePermission && uiState.isSystemGrayscaleEnabled -> "DISABLE WHOLE-PHONE GRAYSCALE"
                        uiState.hasSystemGrayscalePermission -> "ENABLE WHOLE-PHONE GRAYSCALE"
                        else -> "OPEN GRAYSCALE SETTINGS →"
                    },
                    selected = uiState.isSystemGrayscaleEnabled,
                    onClick = onToggleSystemGrayscale,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(12.dp))
            OutlinedMonoButton(
                text = "DO NOT DISTURB SETTINGS →",
                onClick = onOpenDndSettings,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedMonoButton(
                text = "DISPLAY & BRIGHTNESS →",
                onClick = onOpenDisplaySettings,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedMonoButton(
                text = if (uiState.isDefaultLauncher) "DEFAULT HOME APP (STILL) →" else "SET DEFAULT HOME APP →",
                onClick = onOpenHomeSettings,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun MonoSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    val palette = LocalStillPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) palette.ink else palette.inkSubtle,
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) palette.inkMuted else palette.inkSubtle,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = palette.ink,
                activeTrackColor = palette.ink,
                inactiveTrackColor = palette.hairlineStrong,
                disabledThumbColor = palette.inkSubtle,
                disabledActiveTrackColor = palette.hairline,
                disabledInactiveTrackColor = palette.hairline,
            ),
        )
    }
}
