package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.theme.LocalStillPalette
import com.example.ui.theme.StillTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure OLED black minimal standby / lock display shown when launched from Still.
 * Uses showWhenLocked (zero special permissions) and never bypasses device security.
 */
class StillLockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            StillTheme(darkTheme = true) {
                val palette = LocalStillPalette.current
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

                LaunchedEffect(Unit) {
                    while (true) {
                        nowMillis = System.currentTimeMillis()
                        delay(1000L)
                    }
                }

                val timeStr = remember(nowMillis / 1000L) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
                }
                val dateStr = remember(nowMillis / 60000L) {
                    SimpleDateFormat("EEEE · MMM d", Locale.getDefault()).format(Date(nowMillis)).uppercase()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { finish() }
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 80.sp,
                                lineHeight = 84.sp,
                                letterSpacing = (-3.0).sp,
                            ),
                            color = palette.ink.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.inkSubtle,
                            letterSpacing = 2.0.sp,
                        )
                    }

                    Text(
                        text = "tap anywhere to return",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkSubtle.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}
