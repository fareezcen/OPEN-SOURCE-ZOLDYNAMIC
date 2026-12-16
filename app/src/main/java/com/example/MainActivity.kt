package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.IslandTab
import com.example.ui.ZoldynamicViewModel
import com.example.ui.components.FloatingGlassLowerDeck
import com.example.ui.island.LiquidGlassShader
import com.example.ui.screens.LayoutScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ThemeScreen
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.ZoldynamicTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ZoldynamicTheme {
                ZoldynamicAppRoot()
            }
        }
    }
}

@Composable
private fun ZoldynamicAppRoot(
    viewModel: ZoldynamicViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val config by viewModel.config.collectAsStateWithLifecycle()
    val event by viewModel.currentEvent.collectAsStateWithLifecycle()
    val expansion by viewModel.expansion.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val backdrop by viewModel.backdrop.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val ripplePulseTick by viewModel.ripplePulseTick.collectAsStateWithLifecycle()

    // Exact screen coordinates of the floating lower deck for real iOS 26 liquid glass refraction
    var deckCenterX by remember { mutableFloatStateOf(0f) }
    var deckCenterY by remember { mutableFloatStateOf(0f) }
    var deckWidthPx by remember { mutableFloatStateOf(0f) }
    var deckHeightPx by remember { mutableFloatStateOf(0f) }
    var rootOffsetY by remember { mutableFloatStateOf(0f) }

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissions()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, lifecycleEvent ->
            if (lifecycleEvent == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = selectedTab != IslandTab.STUDIO) {
        viewModel.selectTab(IslandTab.STUDIO)
    }

    val openOverlaySettings = {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
    }

    val openNotificationListenerSettings = {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        context.startActivity(intent)
    }

    val requestPostNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MonoBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .onGloballyPositioned { coords ->
                    rootOffsetY = coords.positionInRoot().y
                }
        ) {
            Crossfade(
                targetState = selectedTab,
                animationSpec = tween(durationMillis = 180),
                label = "main_tab_crossfade",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            deckWidthPx > 0f &&
                            deckHeightPx > 0f
                        ) {
                            renderEffect = LiquidGlassShader
                                .createWaterLensEffect(
                                    pillCenterX = deckCenterX,
                                    pillCenterY = deckCenterY - rootOffsetY,
                                    pillWidthPx = deckWidthPx,
                                    pillHeightPx = deckHeightPx,
                                    cornerRadiusPx = deckHeightPx * 0.5f,
                                    refractionStrength = 0.72f,
                                    causticShimmer = 0.45f,
                                    ripplePhase = 0.6f,
                                    pulseProgress = 0f
                                )
                                .asComposeRenderEffect()
                        }
                    }
            ) { tab ->
                when (tab) {
                    IslandTab.STUDIO -> StudioScreen(
                        config = config,
                        event = event,
                        expansion = expansion,
                        backdrop = backdrop,
                        permissions = permissions,
                        ripplePulseTick = ripplePulseTick,
                        onSelectBackdrop = viewModel::selectBackdrop,
                        onSelectIdleStyle = viewModel::setIdleStyle,
                        onToggleExpand = viewModel::toggleExpand,
                        onPlayPause = viewModel::playPause,
                        onNextTrack = viewModel::nextTrack,
                        onPrevTrack = viewModel::prevTrack,
                        onOpenNotification = viewModel::openNotification,
                        onDismissEvent = viewModel::dismissEvent,
                        onVolumeStep = viewModel::simulateVolume,
                        onSimulateMusic = viewModel::simulateMusic,
                        onSimulateNotification = viewModel::simulateNotification,
                        onToggleOverlay = viewModel::setOverlayEnabled,
                        onRequestOverlayPermission = openOverlaySettings,
                        onRequestNotificationAccess = openNotificationListenerSettings,
                        onRequestPostNotificationPermission = requestPostNotifications,
                        onUpdateDetectors = viewModel::updateDetectors
                    )

                    IslandTab.LAYOUT -> LayoutScreen(
                        config = config,
                        event = event,
                        expansion = expansion,
                        backdrop = backdrop,
                        ripplePulseTick = ripplePulseTick,
                        onSelectPowerMode = viewModel::setPowerMode,
                        onUpdateGeometry = viewModel::updateGeometry,
                        onResetGeometry = viewModel::resetGeometry,
                        onToggleExpand = viewModel::toggleExpand,
                        onPlayPause = viewModel::playPause,
                        onNextTrack = viewModel::nextTrack,
                        onPrevTrack = viewModel::prevTrack,
                        onOpenNotification = viewModel::openNotification,
                        onDismissEvent = viewModel::dismissEvent,
                        onVolumeStep = viewModel::simulateVolume
                    )

                    IslandTab.THEME -> ThemeScreen(
                        config = config,
                        event = event,
                        expansion = expansion,
                        backdrop = backdrop,
                        ripplePulseTick = ripplePulseTick,
                        onApplyTheme = viewModel::applyTheme,
                        onToggleExpand = viewModel::toggleExpand,
                        onPlayPause = viewModel::playPause,
                        onNextTrack = viewModel::nextTrack,
                        onPrevTrack = viewModel::prevTrack,
                        onOpenNotification = viewModel::openNotification,
                        onDismissEvent = viewModel::dismissEvent,
                        onVolumeStep = viewModel::simulateVolume
                    )
                }
            }

            FloatingGlassLowerDeck(
                selectedTab = selectedTab,
                onSelectTab = viewModel::selectTab,
                onDeckPositioned = { coords ->
                    val pos = coords.positionInRoot()
                    deckWidthPx = coords.size.width.toFloat()
                    deckHeightPx = coords.size.height.toFloat()
                    deckCenterX = pos.x + deckWidthPx * 0.5f
                    deckCenterY = pos.y + deckHeightPx * 0.5f
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
