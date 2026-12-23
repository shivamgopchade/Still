package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.StillViewModel
import com.example.ui.components.BreathWaveOverlay
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.LocalStillPalette
import com.example.ui.theme.StillTheme
import com.example.widget.StillSwitchWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val widgetRequestStillFlow = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            val viewModel: StillViewModel = viewModel()
            val widgetTrigger by widgetRequestStillFlow.collectAsStateWithLifecycle()
            StillTwoScreenApp(
                viewModel = viewModel,
                widgetRequestStillTrigger = widgetTrigger,
                onThemeIsDarkChanged = {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    )
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(StillSwitchWidgetProvider.EXTRA_REQUEST_STILL_DEFAULT, false) == true) {
            intent.removeExtra(StillSwitchWidgetProvider.EXTRA_REQUEST_STILL_DEFAULT)
            widgetRequestStillFlow.value++
        }
    }
}

@Composable
private fun StillTwoScreenApp(
    viewModel: StillViewModel,
    widgetRequestStillTrigger: Int,
    onThemeIsDarkChanged: (Boolean) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = uiState.isNightCycle
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var resetSearchSignal by remember { mutableIntStateOf(0) }

    LaunchedEffect(isDark) {
        onThemeIsDarkChanged(isDark)
    }

    // Dismiss keyboard & reset search whenever returning home or leaving the Apps screen
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 0) {
            resetSearchSignal++
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshSystemState()
                    viewModel.refreshInstalledApps()
                    viewModel.onReturnedToHome()
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    resetSearchSignal++
                }
                Lifecycle.Event.ON_STOP -> {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    resetSearchSignal++
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* optional: gracefully silent if denied */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2200L)
            viewModel.clearStatusMessage()
        }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemState()
    }

    val selectStillAsDefault: () -> Unit = {
        val roleIntent = viewModel.createDefaultHomeRoleIntent()
        if (roleIntent != null) {
            runCatching { homeRoleLauncher.launch(roleIntent) }
                .onFailure { viewModel.openHomeSettings() }
        } else {
            viewModel.openHomeSettings()
        }
    }

    // When tapped from the Home Switch Widget while Default Home is active, prompt default-home switch
    LaunchedEffect(widgetRequestStillTrigger) {
        if (widgetRequestStillTrigger > 0) {
            val isAlreadyDefault = com.example.data.InstalledAppsRepository(context).isDefaultLauncher()
            if (!isAlreadyDefault) {
                selectStillAsDefault()
            }
        }
    }

    val selectOneUiAsDefault: () -> Unit = {
        viewModel.openOneUiHome()
    }

    BackHandler(enabled = pagerState.currentPage == 1) {
        scope.launch { pagerState.animateScrollToPage(0) }
    }
    BackHandler(enabled = pagerState.currentPage == 0 && uiState.isDefaultLauncher) {
        // Stay calmly on the Home clock screen
    }

    StillTheme(darkTheme = isDark) {
        val palette = LocalStillPalette.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    0 -> HomeScreen(
                        uiState = uiState,
                        onToggleClockSeconds = { viewModel.toggleClockSeconds() },
                        onLaunchApp = { app ->
                            viewModel.onAppClicked(app, bypassDelay = true)
                        },
                    )
                    1 -> AppsScreen(
                        uiState = uiState,
                        resetSearchSignal = resetSearchSignal,
                        onSelectStillDefault = selectStillAsDefault,
                        onSelectOneUiDefault = selectOneUiAsDefault,
                        onUpdateReminderMinutes = { viewModel.setBreathReminderMinutes(it) },
                        onToggleReminderTargetApp = { viewModel.toggleReminderTargetApp(it) },
                        onClearReminderTargetApps = { viewModel.clearReminderTargetApps() },
                        onOpenOverlaySettings = { viewModel.openOverlayPermissionSettings() },
                        onPreviewBreathWave = { viewModel.previewBreathWaveOverlay() },
                        onLaunchApp = { app ->
                            viewModel.onAppClicked(app, bypassDelay = true)
                        },
                        onTogglePinApp = { app -> viewModel.togglePinApp(app) },
                        onOpenAppInfo = { viewModel.openAppInfo(it) },
                        onOpenAppAlerts = { viewModel.openAppNotificationSettings(it) },
                    )
                }
            }

            // Centered non-auto-dismissable reminder popup (user must click the popup itself)
            AnimatedVisibility(
                visible = uiState.showBreathIsland && !uiState.showBreathWaveOverlay,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* intentionally swallow outside taps */ },
                    contentAlignment = Alignment.Center,
                ) {
                    val pillShape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .animateEnterExit(
                                enter = scaleIn(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                    initialScale = 0.88f,
                                ),
                                exit = scaleOut(
                                    animationSpec = tween(180),
                                    targetScale = 0.94f,
                                ),
                            )
                            .padding(horizontal = 28.dp)
                            .clip(pillShape)
                            .background(palette.invertedBg)
                            .border(BorderStroke(1.dp, palette.ink.copy(alpha = 0.25f)), pillShape)
                            .clickable(role = Role.Button) {
                                viewModel.dismissBreathIsland()
                            }
                            .padding(horizontal = 28.dp, vertical = 24.dp)
                            .testTag("breath_island_alert"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.invertedInk),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "take a deep breath",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = palette.invertedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "step outside for a moment",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.invertedInk.copy(alpha = 0.72f),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.invertedInk)
                                    .padding(horizontal = 24.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "OK",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.4.sp,
                                    ),
                                    color = palette.invertedBg,
                                )
                            }
                        }
                    }
                }
            }

            // Full-screen wavy white-over-black 15-second slow-down screen (after >3 dismisses)
            AnimatedVisibility(
                visible = uiState.showBreathWaveOverlay,
                enter = fadeIn(tween(450)),
                exit = fadeOut(tween(500)),
                modifier = Modifier.fillMaxSize(),
            ) {
                BreathWaveOverlay(
                    durationSeconds = 12,
                    onComplete = { viewModel.completeBreathWaveOverlay() },
                )
            }

            AnimatedVisibility(
                visible = uiState.statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 48.dp, start = 24.dp, end = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(palette.invertedBg)
                        .border(BorderStroke(1.dp, palette.ink))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = uiState.statusMessage.orEmpty().uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.invertedInk,
                    )
                }
            }
        }
    }
}
