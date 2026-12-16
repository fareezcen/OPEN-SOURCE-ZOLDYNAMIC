package com.example.data

import android.content.Context
import android.media.AudioManager
import android.media.session.MediaController
import com.example.model.IslandEvent
import com.example.model.PillExpansion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DynamicIslandStateCoordinator private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _currentEvent = MutableStateFlow<IslandEvent>(IslandEvent.Idle)
    val currentEvent: StateFlow<IslandEvent> = _currentEvent.asStateFlow()

    private val _expansion = MutableStateFlow(PillExpansion.COLLAPSED)
    val expansion: StateFlow<PillExpansion> = _expansion.asStateFlow()

    private val _ripplePulseTick = MutableStateFlow(0)
    val ripplePulseTick: StateFlow<Int> = _ripplePulseTick.asStateFlow()

    private var activeMusic: IslandEvent.Music? = null
    private var activeMediaController: MediaController? = null
    private var transientResetJob: Job? = null
    private var simulatedProgressJob: Job? = null

    fun triggerRipplePulse() {
        _ripplePulseTick.value += 1
    }

    fun toggleExpanded() {
        triggerRipplePulse()
        _expansion.value = when (_expansion.value) {
            PillExpansion.EXPANDED -> {
                if (_currentEvent.value is IslandEvent.Idle) PillExpansion.COLLAPSED
                else PillExpansion.COMPACT_ACTIVITY
            }
            PillExpansion.COMPACT_ACTIVITY,
            PillExpansion.COLLAPSED -> PillExpansion.EXPANDED
        }
    }

    fun collapse() {
        _expansion.value = if (_currentEvent.value is IslandEvent.Idle) {
            PillExpansion.COLLAPSED
        } else {
            PillExpansion.COMPACT_ACTIVITY
        }
    }

    fun dismissCurrentEvent() {
        transientResetJob?.cancel()
        when (_currentEvent.value) {
            is IslandEvent.Music -> {
                simulatedProgressJob?.cancel()
                activeMusic = null
                _currentEvent.value = IslandEvent.Idle
                _expansion.value = PillExpansion.COLLAPSED
            }
            is IslandEvent.Notification,
            is IslandEvent.Volume -> {
                restoreMusicOrIdle()
            }
            IslandEvent.Idle -> {
                _expansion.value = PillExpansion.COLLAPSED
            }
        }
        triggerRipplePulse()
    }

    fun onLiveMusicUpdated(music: IslandEvent.Music?, controller: MediaController?) {
        activeMusic = music
        activeMediaController = controller
        if (music != null) {
            simulatedProgressJob?.cancel()
            if (_currentEvent.value !is IslandEvent.Volume && _currentEvent.value !is IslandEvent.Notification) {
                _currentEvent.value = music
                if (_expansion.value == PillExpansion.COLLAPSED) {
                    _expansion.value = PillExpansion.COMPACT_ACTIVITY
                }
            }
            triggerRipplePulse()
        } else if (_currentEvent.value is IslandEvent.Music && !(_currentEvent.value as IslandEvent.Music).isSimulated) {
            _currentEvent.value = IslandEvent.Idle
            _expansion.value = PillExpansion.COLLAPSED
        }
    }

    fun onNotificationPosted(notification: IslandEvent.Notification) {
        transientResetJob?.cancel()
        _currentEvent.value = notification
        _expansion.value = PillExpansion.COMPACT_ACTIVITY
        triggerRipplePulse()

        transientResetJob = scope.launch {
            delay(4600L)
            if (_currentEvent.value is IslandEvent.Notification && _expansion.value != PillExpansion.EXPANDED) {
                restoreMusicOrIdle()
            }
        }
    }

    fun onVolumeChanged(volume: IslandEvent.Volume) {
        transientResetJob?.cancel()
        _currentEvent.value = volume
        _expansion.value = PillExpansion.COMPACT_ACTIVITY
        triggerRipplePulse()

        transientResetJob = scope.launch {
            delay(2300L)
            if (_currentEvent.value is IslandEvent.Volume && _expansion.value != PillExpansion.EXPANDED) {
                restoreMusicOrIdle()
            }
        }
    }

    fun simulateMusic() {
        transientResetJob?.cancel()
        simulatedProgressJob?.cancel()
        val sampleMusic = IslandEvent.Music(
            title = "Midnight Glass",
            artist = "Zoltan & Echoes",
            packageName = appContext.packageName,
            isPlaying = true,
            progress = 0.24f,
            isSimulated = true
        )
        activeMusic = sampleMusic
        activeMediaController = null
        _currentEvent.value = sampleMusic
        _expansion.value = PillExpansion.COMPACT_ACTIVITY
        triggerRipplePulse()

        simulatedProgressJob = scope.launch {
            while (true) {
                delay(1000L)
                val current = activeMusic
                if (current != null && current.isSimulated && current.isPlaying) {
                    val nextProgress = if (current.progress >= 0.98f) 0.05f else current.progress + 0.02f
                    val updated = current.copy(progress = nextProgress)
                    activeMusic = updated
                    if (_currentEvent.value is IslandEvent.Music) {
                        _currentEvent.value = updated
                    }
                }
            }
        }
    }

    fun simulateNotification() {
        onNotificationPosted(
            IslandEvent.Notification(
                id = "sim_${System.currentTimeMillis()}",
                appName = "Pesan Masuk",
                title = "Arif Pratama",
                body = "Desain Liquid Glass barusan terlihat sangat jernih di layar.",
                isSimulated = true
            )
        )
    }

    fun simulateVolumeStep(delta: Int = 1) {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val nextVol = (currentVol + delta).coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
        }
        onVolumeChanged(
            IslandEvent.Volume(
                level = nextVol,
                maxLevel = maxVol,
                isMuted = nextVol == 0,
                streamLabel = "Media"
            )
        )
    }

    fun setVolumeLevel(level: Int) {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = level.coerceIn(0, maxVol)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
        }
        onVolumeChanged(
            IslandEvent.Volume(
                level = clamped,
                maxLevel = maxVol,
                isMuted = clamped == 0,
                streamLabel = "Media"
            )
        )
    }

    fun toggleMusicPlayPause() {
        triggerRipplePulse()
        val controller = activeMediaController
        val current = _currentEvent.value as? IslandEvent.Music ?: activeMusic ?: return
        if (controller != null && !current.isSimulated) {
            if (current.isPlaying) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            val toggled = current.copy(isPlaying = !current.isPlaying)
            activeMusic = toggled
            _currentEvent.value = toggled
        }
    }

    fun skipNextTrack() {
        triggerRipplePulse()
        val controller = activeMediaController
        val current = _currentEvent.value as? IslandEvent.Music ?: activeMusic ?: return
        if (controller != null && !current.isSimulated) {
            controller.transportControls.skipToNext()
        } else {
            val next = current.copy(
                title = if (current.title == "Midnight Glass") "Still Water Drift" else "Midnight Glass",
                artist = if (current.title == "Midnight Glass") "Nara Acoustics" else "Zoltan & Echoes",
                progress = 0.08f,
                isPlaying = true
            )
            activeMusic = next
            _currentEvent.value = next
        }
    }

    fun skipPreviousTrack() {
        triggerRipplePulse()
        val controller = activeMediaController
        val current = _currentEvent.value as? IslandEvent.Music ?: activeMusic ?: return
        if (controller != null && !current.isSimulated) {
            controller.transportControls.skipToPrevious()
        } else {
            val prev = current.copy(
                title = if (current.title == "Clear Horizon") "Midnight Glass" else "Clear Horizon",
                artist = if (current.title == "Clear Horizon") "Zoltan & Echoes" else "Sora Mono",
                progress = 0.05f,
                isPlaying = true
            )
            activeMusic = prev
            _currentEvent.value = prev
        }
    }

    fun openActiveNotification() {
        val notif = _currentEvent.value as? IslandEvent.Notification ?: return
        runCatching {
            notif.contentIntent?.send()
        }
        dismissCurrentEvent()
    }

    private fun restoreMusicOrIdle() {
        val music = activeMusic
        if (music != null) {
            _currentEvent.value = music
            _expansion.value = PillExpansion.COMPACT_ACTIVITY
        } else {
            _currentEvent.value = IslandEvent.Idle
            _expansion.value = PillExpansion.COLLAPSED
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: DynamicIslandStateCoordinator? = null

        fun getInstance(context: Context): DynamicIslandStateCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DynamicIslandStateCoordinator(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
