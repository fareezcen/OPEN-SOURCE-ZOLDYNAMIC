package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.DynamicIslandStateCoordinator
import com.example.data.IslandPreferencesRepository
import com.example.model.IslandConfig
import com.example.model.PowerMode
import com.example.ui.island.LiquidGlassIslandPill
import com.example.ui.theme.ZoldynamicTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class DynamicOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var prefsRepo: IslandPreferencesRepository
    private lateinit var coordinator: DynamicIslandStateCoordinator

    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var latestConfig: IslandConfig = IslandConfig()
    private var volumeReceiver: VolumeChangeReceiver? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefsRepo = IslandPreferencesRepository.getInstance(applicationContext)
        coordinator = DynamicIslandStateCoordinator.getInstance(applicationContext)

        createNotificationChannel()
        startAsForeground(latestConfig.powerMode)

        volumeReceiver = VolumeChangeReceiver(
            coordinator = coordinator,
            isEnabledProvider = { latestConfig.detectVolume }
        ).also { it.register(this) }

        if (Settings.canDrawOverlays(this)) {
            attachOverlayWindow()
        }

        scope.launch {
            prefsRepo.configFlow.collect { config ->
                val powerChanged = latestConfig.powerMode != config.powerMode
                latestConfig = config
                if (!config.overlayEnabled || !Settings.canDrawOverlays(this@DynamicOverlayService)) {
                    stopSelf()
                    return@collect
                }
                updateOverlayLayoutParams(config)
                if (powerChanged) {
                    updateForegroundNotification(config.powerMode)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            attachOverlayWindow()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun attachOverlayWindow() {
        val owner = OverlayLifecycleOwner().also {
            it.performRestore()
            it.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            it.handleLifecycleEvent(Lifecycle.Event.ON_START)
            it.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner = owner

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = computeOffsetXPx(latestConfig.offsetXFraction)
            y = dpToPx(latestConfig.offsetYDp)
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val config by prefsRepo.configFlow.collectAsState(initial = latestConfig)
                val event by coordinator.currentEvent.collectAsState()
                val expansion by coordinator.expansion.collectAsState()
                val pulseTick by coordinator.ripplePulseTick.collectAsState()

                ZoldynamicTheme {
                    Box(
                        modifier = Modifier
                            .wrapContentSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LiquidGlassIslandPill(
                            config = config,
                            event = event,
                            expansion = expansion,
                            ripplePulseTick = pulseTick,
                            onToggleExpand = { coordinator.toggleExpanded() },
                            onPlayPause = { coordinator.toggleMusicPlayPause() },
                            onNextTrack = { coordinator.skipNextTrack() },
                            onPrevTrack = { coordinator.skipPreviousTrack() },
                            onOpenNotification = { coordinator.openActiveNotification() },
                            onDismissEvent = { coordinator.dismissCurrentEvent() },
                            onVolumeStep = { delta -> coordinator.simulateVolumeStep(delta) },
                            maxExpandedWidth = 316.dp
                        )
                    }
                }
            }
        }

        overlayView = composeView
        runCatching {
            windowManager.addView(composeView, params)
        }
    }

    private fun updateOverlayLayoutParams(config: IslandConfig) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        params.x = computeOffsetXPx(config.offsetXFraction)
        params.y = dpToPx(config.offsetYDp)
        runCatching {
            if (view.isAttachedToWindow) {
                windowManager.updateViewLayout(view, params)
            }
        }
    }

    private fun computeOffsetXPx(fraction: Float): Int {
        val widthPx = resources.displayMetrics.widthPixels
        return (widthPx * 0.42f * fraction).roundToInt()
    }

    private fun dpToPx(dp: Float): Int {
        return (dp * resources.displayMetrics.density).roundToInt()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(powerMode: PowerMode): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val bodyText = if (powerMode == PowerMode.STANDARD) {
            getString(R.string.overlay_notif_body_standard)
        } else {
            getString(R.string.overlay_notif_body_eco)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_zoldynamic_water)
            .setContentTitle(getString(R.string.overlay_notif_title))
            .setContentText(bodyText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun startAsForeground(powerMode: PowerMode) {
        val notification = buildNotification(powerMode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateForegroundNotification(powerMode: PowerMode) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(powerMode))
    }

    override fun onDestroy() {
        super.onDestroy()
        volumeReceiver?.unregister(this)
        overlayView?.let { view ->
            runCatching {
                if (view.isAttachedToWindow) {
                    windowManager.removeView(view)
                }
            }
        }
        lifecycleOwner?.let { owner ->
            owner.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            owner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        overlayView = null
        lifecycleOwner = null
        scope.cancel()
    }

    private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateRegistryController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateRegistryController.savedStateRegistry

        fun performRestore() {
            savedStateRegistryController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }
    }

    companion object {
        private const val CHANNEL_ID = "zoldynamic_overlay_channel"
        private const val NOTIFICATION_ID = 2601
    }
}
