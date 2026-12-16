package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DynamicIslandStateCoordinator
import com.example.data.IslandPreferencesRepository
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import com.example.model.IslandTab
import com.example.model.PillExpansion
import com.example.model.PillIdleStyle
import com.example.model.PillThemeConfig
import com.example.model.PowerMode
import com.example.model.StudioBackdrop
import com.example.model.SystemPermissionsState
import com.example.service.DynamicOverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ZoldynamicViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = IslandPreferencesRepository.getInstance(appContext)
    private val coordinator = DynamicIslandStateCoordinator.getInstance(appContext)

    val config: StateFlow<IslandConfig> = prefsRepo.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = IslandConfig()
    )

    val currentEvent: StateFlow<IslandEvent> = coordinator.currentEvent
    val expansion: StateFlow<PillExpansion> = coordinator.expansion
    val ripplePulseTick: StateFlow<Int> = coordinator.ripplePulseTick

    private val _selectedTab = MutableStateFlow(IslandTab.STUDIO)
    val selectedTab: StateFlow<IslandTab> = _selectedTab.asStateFlow()

    private val _backdrop = MutableStateFlow(StudioBackdrop.LIQUID_MESH)
    val backdrop: StateFlow<StudioBackdrop> = _backdrop.asStateFlow()

    private val _permissions = MutableStateFlow(readPermissions())
    val permissions: StateFlow<SystemPermissionsState> = _permissions.asStateFlow()

    init {
        refreshPermissions()
    }

    fun selectTab(tab: IslandTab) {
        _selectedTab.value = tab
    }

    fun selectBackdrop(backdrop: StudioBackdrop) {
        _backdrop.value = backdrop
        coordinator.triggerRipplePulse()
    }

    fun refreshPermissions() {
        val currentPerms = readPermissions()
        _permissions.value = currentPerms
        if (config.value.overlayEnabled && currentPerms.canDrawOverlays) {
            startOverlayService()
        }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !Settings.canDrawOverlays(appContext)) {
                prefsRepo.setOverlayEnabled(false)
                return@launch
            }
            prefsRepo.setOverlayEnabled(enabled)
            if (enabled) {
                startOverlayService()
            } else {
                stopOverlayService()
            }
        }
    }

    fun setPowerMode(mode: PowerMode) {
        viewModelScope.launch {
            prefsRepo.setPowerMode(mode)
            coordinator.triggerRipplePulse()
        }
    }

    fun setIdleStyle(style: PillIdleStyle) {
        viewModelScope.launch {
            prefsRepo.setIdleStyle(style)
            coordinator.triggerRipplePulse()
        }
    }

    fun updateGeometry(
        offsetXFraction: Float? = null,
        offsetYDp: Float? = null,
        widthDp: Float? = null,
        heightDp: Float? = null,
        cornerRadiusDp: Float? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updateGeometry(
                offsetXFraction = offsetXFraction,
                offsetYDp = offsetYDp,
                widthDp = widthDp,
                heightDp = heightDp,
                cornerRadiusDp = cornerRadiusDp
            )
        }
    }

    fun resetGeometry() {
        viewModelScope.launch {
            prefsRepo.resetGeometryDefaults()
            coordinator.triggerRipplePulse()
        }
    }

    fun updateDetectors(
        detectMusic: Boolean? = null,
        detectNotifications: Boolean? = null,
        detectVolume: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsRepo.updateDetectors(detectMusic, detectNotifications, detectVolume)
        }
    }

    fun applyTheme(theme: PillThemeConfig) {
        viewModelScope.launch {
            prefsRepo.updatePillTheme(theme)
            coordinator.triggerRipplePulse()
        }
    }

    fun toggleExpand() = coordinator.toggleExpanded()
    fun playPause() = coordinator.toggleMusicPlayPause()
    fun nextTrack() = coordinator.skipNextTrack()
    fun prevTrack() = coordinator.skipPreviousTrack()
    fun openNotification() = coordinator.openActiveNotification()
    fun dismissEvent() = coordinator.dismissCurrentEvent()
    fun simulateMusic() = coordinator.simulateMusic()
    fun simulateNotification() = coordinator.simulateNotification()
    fun simulateVolume(delta: Int) = coordinator.simulateVolumeStep(delta)

    private fun startOverlayService() {
        val intent = Intent(appContext, DynamicOverlayService::class.java)
        ContextCompat.startForegroundService(appContext, intent)
    }

    private fun stopOverlayService() {
        val intent = Intent(appContext, DynamicOverlayService::class.java)
        appContext.stopService(intent)
    }

    private fun readPermissions(): SystemPermissionsState {
        val overlayOk = Settings.canDrawOverlays(appContext)
        val listenerOk = NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
        val postNotifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return SystemPermissionsState(
            canDrawOverlays = overlayOk,
            notificationAccessGranted = listenerOk,
            postNotificationsGranted = postNotifOk
        )
    }
}
