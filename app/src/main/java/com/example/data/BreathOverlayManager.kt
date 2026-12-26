package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/**
 * Displays the centered non-auto-dismissable breath reminder popup and the
 * 15-second wavy white-over-black breathing overlay directly on top of ANY
 * opened app using WindowManager TYPE_APPLICATION_OVERLAY.
 *
 * Uses native Android Views so it requires no Activity lifecycle and runs
 * smoothly at full display refresh rate (120Hz OLED).
 */
class BreathOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private var popupRootView: View? = null
    private var waveRootView: View? = null
    private var timerRootView: View? = null
    private var timerTextView: TextView? = null
    private var timerTempHidden: Boolean = false

    val isShowingAny: Boolean
        get() = popupRootView != null || waveRootView != null

    val isShowingPopup: Boolean
        get() = popupRootView != null

    val isShowingWave: Boolean
        get() = waveRootView != null

    fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun openOverlayPermissionSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun showReminderPopup(onPopupClicked: () -> Unit): Boolean {
        val wm = windowManager ?: return false
        if (!canDrawOverlays()) return false
        if (popupRootView != null || waveRootView != null) return true

        val monoFont = ResourcesCompat.getFont(context, R.font.ibm_plex_mono) ?: Typeface.MONOSPACE

        // Full-screen translucent dim scrim; taps outside the card do NOT dismiss it
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.argb(145, 0, 0, 0))
            isClickable = true
            isFocusable = true
        }

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(28f)
            setColor(Color.parseColor("#F2F2F2"))
            setStroke(dpInt(1f), Color.argb(50, 24, 24, 24))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBg
            setPadding(dpInt(28f), dpInt(24f), dpInt(28f), dpInt(22f))
            isClickable = true
            isFocusable = true
            elevation = dp(12f)
        }

        // Title row with minimal solid dot indicator
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dotView = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#111111"))
            }
        }
        titleRow.addView(dotView, LinearLayout.LayoutParams(dpInt(8f), dpInt(8f)).apply {
            marginEnd = dpInt(10f)
        })

        val titleText = TextView(context).apply {
            text = "take a deep breath"
            setTextColor(Color.parseColor("#111111"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        titleRow.addView(titleText)
        card.addView(titleRow)

        val subtitleText = TextView(context).apply {
            text = "step outside for a moment"
            setTextColor(Color.argb(185, 17, 17, 17))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = monoFont
            gravity = Gravity.CENTER
        }
        card.addView(
            subtitleText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpInt(8f)
            },
        )

        val actionHint = TextView(context).apply {
            text = "OK"
            setTextColor(Color.parseColor("#F2F2F2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.create(monoFont, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999f)
                setColor(Color.parseColor("#111111"))
            }
            setPadding(dpInt(24f), dpInt(10f), dpInt(24f), dpInt(10f))
        }
        card.addView(
            actionHint,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = dpInt(18f)
            },
        )

        // Only clicking the popup itself dismisses and counts it
        val dismissAction = View.OnClickListener {
            dismissPopup()
            onPopupClicked()
        }
        card.setOnClickListener(dismissAction)
        actionHint.setOnClickListener(dismissAction)

        root.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ).apply {
                leftMargin = dpInt(28f)
                rightMargin = dpInt(28f)
            },
        )

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
        }

        return runCatching {
            wm.addView(root, params)
            popupRootView = root
            syncTimerIslandVisibility()
            true
        }.getOrDefault(false)
    }

    fun dismissPopup() {
        val view = popupRootView ?: return
        popupRootView = null
        runCatching { windowManager?.removeViewImmediate(view) }
        syncTimerIslandVisibility()
    }

    fun showWaveOverlay(durationSeconds: Int = 12, onComplete: () -> Unit): Boolean {
        val wm = windowManager ?: return false
        if (!canDrawOverlays()) return false
        dismissPopup()
        dismissWave()

        val waveView = NativeBreathWaveView(context, durationSeconds) {
            dismissWave()
            onComplete()
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE,
        ).apply {
            gravity = Gravity.CENTER
        }

        return runCatching {
            wm.addView(waveView, params)
            waveRootView = waveView
            syncTimerIslandVisibility()
            true
        }.getOrDefault(false)
    }

    fun dismissWave() {
        val view = waveRootView ?: return
        waveRootView = null
        runCatching { windowManager?.removeViewImmediate(view) }
        syncTimerIslandVisibility()
    }

    fun showTimerIsland(initialText: String): Boolean {
        val wm = windowManager ?: return false
        if (!canDrawOverlays()) return false

        val existing = timerRootView
        if (existing != null) {
            timerTextView?.text = initialText
            syncTimerIslandVisibility()
            return true
        }

        val spaceMono = ResourcesCompat.getFont(context, R.font.space_mono) ?: Typeface.MONOSPACE

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(999f)
                setColor(Color.parseColor("#E80D0D0D"))
                setStroke(dpInt(1f), Color.parseColor("#55FFFFFF"))
            }
            setPadding(dpInt(12f), dpInt(5f), dpInt(12f), dpInt(5f))
            elevation = dp(6f)
        }

        val dotView = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
            }
        }
        pill.addView(
            dotView,
            LinearLayout.LayoutParams(dpInt(5f), dpInt(5f)).apply {
                marginEnd = dpInt(6f)
            },
        )

        val timeText = TextView(context).apply {
            text = initialText
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(spaceMono, Typeface.BOLD)
            fontFeatureSettings = "tnum"
            includeFontPadding = false
            gravity = Gravity.CENTER
        }
        pill.addView(timeText)

        if (timerTempHidden || popupRootView != null || waveRootView != null) {
            pill.visibility = View.GONE
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = getStatusBarHeight() + dpInt(6f)
        }

        return runCatching {
            wm.addView(pill, params)
            timerRootView = pill
            timerTextView = timeText
            true
        }.getOrDefault(false)
    }

    fun updateTimerIsland(text: String) {
        val textView = timerTextView ?: return
        if (textView.text?.toString() != text) {
            textView.text = text
        }
    }

    fun hideTimerIsland() {
        val view = timerRootView ?: run {
            timerTempHidden = false
            return
        }
        timerRootView = null
        timerTextView = null
        timerTempHidden = false
        runCatching { windowManager?.removeViewImmediate(view) }
    }

    fun setTimerIslandTemporarilyHidden(hidden: Boolean) {
        timerTempHidden = hidden
        syncTimerIslandVisibility()
    }

    private fun syncTimerIslandVisibility() {
        val view = timerRootView ?: return
        val shouldShow = !timerTempHidden && popupRootView == null && waveRootView == null
        view.visibility = if (shouldShow) View.VISIBLE else View.GONE
    }

    private fun getStatusBarHeight(): Int {
        val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) context.resources.getDimensionPixelSize(resId) else dpInt(24f)
    }

    fun dismissAll() {
        dismissPopup()
        dismissWave()
        hideTimerIsland()
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.resources.displayMetrics)

    private fun dpInt(value: Float): Int = dp(value).toInt()
}

/**
 * High-contrast OLED black view rendering 3 layered sinusoidal white waves
 * rising from bottom to mid-screen over 15 seconds with countdown & breath cue.
 */
private class NativeBreathWaveView(
    context: Context,
    private val durationSeconds: Int,
    private val onFinished: () -> Unit,
) : View(context) {

    private val spaceMono = ResourcesCompat.getFont(context, R.font.space_mono) ?: Typeface.MONOSPACE
    private val plexMono = ResourcesCompat.getFont(context, R.font.ibm_plex_mono) ?: Typeface.MONOSPACE

    private val startElapsed = SystemClock.uptimeMillis()
    private var completed = false

    private val backWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(42, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val midWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(88, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val frontWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 255, 255, 255)
        textAlign = Paint.Align.CENTER
        typeface = plexMono
        textSize = sp(13f)
        letterSpacing = 0.2f
    }
    private val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = spaceMono
        textSize = sp(68f)
        fontFeatureSettings = "tnum"
    }
    private val phasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(plexMono, Typeface.BOLD)
        textSize = sp(16f)
        letterSpacing = 0.22f
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 255, 255, 255)
        textAlign = Paint.Align.CENTER
        typeface = plexMono
        textSize = sp(12f)
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(38, 0, 0, 0)
        style = Paint.Style.FILL
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 0, 0, 0)
        style = Paint.Style.FILL
    }

    private val wavePath = Path()

    override fun onDraw(canvas: Canvas) {
        val elapsedSec = ((SystemClock.uptimeMillis() - startElapsed) / 1000f).coerceAtLeast(0f)
        val clampedSec = elapsedSec.coerceAtMost(durationSeconds.toFloat())
        val progress = (clampedSec / durationSeconds.toFloat()).coerceIn(0f, 1f)
        val remaining = ceil((durationSeconds - clampedSec).coerceAtLeast(0f)).toInt()

        canvas.drawColor(Color.BLACK)

        val w = width.toFloat()
        val h = height.toFloat()
        val waveHeight = computeWaveHeight(clampedSec)
        val levelY = h * (1f - waveHeight)

        val phasePrimary = (elapsedSec / 3.6f) * (2f * PI).toFloat()
        val phaseSecondary = -(elapsedSec / 5.2f) * (2f * PI).toFloat()

        drawWave(canvas, w, h, levelY - dp(26f), dp(20f), 1.15f, phaseSecondary + 1.1f, backWavePaint)
        drawWave(canvas, w, h, levelY - dp(12f), dp(16f), 1.35f, phaseSecondary, midWavePaint)
        drawWave(canvas, w, h, levelY, dp(14f), 1.25f, phasePrimary, frontWavePaint)

        // Centered countdown & breathing cue safely in the upper black half
        val cx = w / 2f
        val topBase = h * 0.17f
        canvas.drawText("TAKE A DEEP BREATH", cx, topBase, eyebrowPaint)
        canvas.drawText(remaining.toString(), cx, topBase + dp(82f), countPaint)

        val phaseLabel = when {
            clampedSec < 4f -> "INHALE"
            clampedSec < 6f -> "HOLD"
            else -> "EXHALE"
        }
        canvas.drawText(phaseLabel, cx, topBase + dp(128f), phasePaint)
        canvas.drawText("slow down · step outside", cx, topBase + dp(156f), subPaint)

        // Whisper-thin progress line near bottom inside white wave
        val barMargin = dp(48f)
        val barY = h - dp(42f)
        val barH = dp(2f)
        val barW = (w - barMargin * 2f).coerceAtLeast(1f)
        canvas.drawRect(barMargin, barY, barMargin + barW, barY + barH, trackPaint)
        canvas.drawRect(barMargin, barY, barMargin + barW * progress, barY + barH, progressPaint)

        if (elapsedSec >= durationSeconds.toFloat()) {
            if (!completed) {
                completed = true
                post(onFinished)
            }
        } else {
            postInvalidateOnAnimation()
        }
    }

    private fun drawWave(
        canvas: Canvas,
        width: Float,
        height: Float,
        levelY: Float,
        amplitude: Float,
        frequency: Float,
        phase: Float,
        paint: Paint,
    ) {
        wavePath.reset()
        val steps = 48
        val stepX = width / steps
        wavePath.moveTo(0f, height)
        for (i in 0..steps) {
            val x = i * stepX
            val y = levelY + (sin((x / width) * frequency * 2f * PI + phase) * amplitude).toFloat()
            if (i == 0) {
                wavePath.lineTo(x, y)
            } else {
                val prevX = (i - 1) * stepX
                val prevY = levelY + (sin((prevX / width) * frequency * 2f * PI + phase) * amplitude).toFloat()
                wavePath.quadTo(prevX, prevY, (prevX + x) / 2f, (prevY + y) / 2f)
            }
        }
        wavePath.lineTo(width, height)
        wavePath.close()
        canvas.drawPath(wavePath, paint)
    }

    private fun computeWaveHeight(t: Float): Float {
        // 4s inhale (0.08 -> 0.50), 2s hold (0.50 gentle crest), 6s exhale (0.50 -> 0.08)
        return when {
            t < 4f -> {
                val f = easeInOut((t / 4f).coerceIn(0f, 1f))
                0.08f + 0.42f * f
            }
            t < 6f -> {
                val f = ((t - 4f) / 2f).coerceIn(0f, 1f)
                0.50f + 0.02f * sin(f * PI).toFloat()
            }
            else -> {
                val f = easeInOut(((t - 6f) / 6f).coerceIn(0f, 1f))
                0.50f - 0.42f * f
            }
        }
    }

    private fun easeInOut(x: Float): Float =
        if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f) / 2f

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)
}
