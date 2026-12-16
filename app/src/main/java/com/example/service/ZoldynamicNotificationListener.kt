package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.DynamicIslandStateCoordinator
import com.example.data.IslandPreferencesRepository
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ZoldynamicNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var coordinator: DynamicIslandStateCoordinator
    private lateinit var prefsRepo: IslandPreferencesRepository

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var latestConfig: IslandConfig = IslandConfig()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaUpdate(activeController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaUpdate(activeController)
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachPrimaryController(controllers)
        }

    override fun onCreate() {
        super.onCreate()
        coordinator = DynamicIslandStateCoordinator.getInstance(applicationContext)
        prefsRepo = IslandPreferencesRepository.getInstance(applicationContext)
        scope.launch {
            prefsRepo.configFlow.collect { config ->
                latestConfig = config
                if (!config.detectMusic) {
                    coordinator.onLiveMusicUpdated(null, null)
                }
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(this, ZoldynamicNotificationListener::class.java)
        runCatching {
            val sessions = mediaSessionManager?.getActiveSessions(component)
            attachPrimaryController(sessions)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            activeController?.unregisterCallback(controllerCallback)
        }
        activeController = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        if (sbn.isOngoing) return

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        scope.launch {
            val config = prefsRepo.configFlow.first()
            if (!config.detectNotifications) return@launch

            val appName = runCatching {
                val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
                packageManager.getApplicationLabel(appInfo).toString()
            }.getOrDefault(sbn.packageName.substringAfterLast('.'))

            coordinator.onNotificationPosted(
                IslandEvent.Notification(
                    id = sbn.key ?: "${sbn.packageName}_${sbn.id}",
                    appName = appName,
                    title = title.ifEmpty { appName },
                    body = text.ifEmpty { "Notifikasi baru" },
                    timestampMs = sbn.postTime,
                    contentIntent = notification.contentIntent,
                    isSimulated = false
                )
            )
        }
    }

    private fun attachPrimaryController(controllers: List<MediaController>?) {
        activeController?.unregisterCallback(controllerCallback)
        val picked = controllers?.firstOrNull { controller ->
            val state = controller.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        } ?: controllers?.firstOrNull()

        activeController = picked
        picked?.registerCallback(controllerCallback)
        pushMediaUpdate(picked)
    }

    private fun pushMediaUpdate(controller: MediaController?) {
        if (!latestConfig.detectMusic || controller == null) {
            coordinator.onLiveMusicUpdated(null, null)
            return
        }
        val state = controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING ||
            state?.state == PlaybackState.STATE_BUFFERING
        val isActive = isPlaying || state?.state == PlaybackState.STATE_PAUSED

        if (!isActive) {
            coordinator.onLiveMusicUpdated(null, null)
            return
        }

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Sedang Diputar"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: controller.packageName.substringAfterLast('.')
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1L) ?: 180_000L
        val pos = (state?.position ?: 0L).coerceIn(0L, duration)
        val progress = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

        coordinator.onLiveMusicUpdated(
            music = IslandEvent.Music(
                title = title,
                artist = artist,
                packageName = controller.packageName,
                isPlaying = isPlaying,
                progress = progress,
                isSimulated = false
            ),
            controller = controller
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
