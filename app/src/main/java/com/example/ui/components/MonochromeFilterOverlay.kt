package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.example.data.model.MonochromeFilterConfig
import com.example.ui.theme.CoolSlateWash
import com.example.ui.theme.WarmPaperWash
import kotlin.random.Random

/**
 * Applies the user's custom monochrome filter across any wrapped composable subtree:
 * - Real ColorMatrix desaturation (0% to 100% grayscale)
 * - Contrast & brightness curve transformation
 * - Optional subtle Warm Paper / Cool Slate e-ink tint wash
 * - Optional delicate procedural paper grain overlay
 */
@Composable
fun MonochromeFilterSurface(
    config: MonochromeFilterConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colorFilter = remember(
        config.enabled,
        config.desaturation,
        config.contrast,
        config.brightness,
    ) {
        if (!config.enabled) null else buildMonochromeColorFilter(config)
    }

    val grainPoints = remember {
        val rng = Random(2026)
        List(420) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextFloat())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithContent {
                if (colorFilter != null) {
                    val layerPaint = Paint().apply {
                        this.colorFilter = colorFilter
                    }
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), layerPaint)
                        drawContent()
                        canvas.restore()
                    }
                } else {
                    drawContent()
                }
            },
    ) {
        content()

        // Optional subtle warm paper or cool slate tint wash
        if (config.enabled && config.warmTint > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarmPaperWash.copy(alpha = config.warmTint)),
            )
        } else if (config.enabled && config.coolTint > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CoolSlateWash.copy(alpha = config.coolTint)),
            )
        }

        // Optional ultra-delicate procedural e-ink paper grain
        if (config.enabled && config.grainEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                grainPoints.forEach { (nx, ny, alphaSeed) ->
                    val alpha = 0.025f + alphaSeed * 0.035f
                    drawCircle(
                        color = if (alphaSeed > 0.5f) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha),
                        radius = 1.2f,
                        center = Offset(nx * size.width, ny * size.height),
                        blendMode = BlendMode.SrcOver,
                    )
                }
            }
        }
    }
}

private fun buildMonochromeColorFilter(config: MonochromeFilterConfig): ColorFilter {
    val saturation = (1f - config.desaturation).coerceIn(0f, 1f)
    val satMatrix = ColorMatrix().apply { setToSaturation(saturation) }

    val c = config.contrast.coerceIn(0.7f, 1.5f)
    val b = config.brightness.coerceIn(0.5f, 1.2f)
    val scale = c * b
    val translate = (-0.5f * c + 0.5f) * 255f

    val toneMatrix = ColorMatrix(
        floatArrayOf(
            scale, 0f, 0f, 0f, translate,
            0f, scale, 0f, 0f, translate,
            0f, 0f, scale, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    )

    // Combine saturation followed by contrast/brightness tone transform
    toneMatrix.timesAssign(satMatrix)
    return ColorFilter.colorMatrix(toneMatrix)
}
