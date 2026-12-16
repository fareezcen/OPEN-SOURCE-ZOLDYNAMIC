package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.example.data.DynamicIslandStateCoordinator
import com.example.model.IslandEvent

class VolumeChangeReceiver(
    private val coordinator: DynamicIslandStateCoordinator,
    private val isEnabledProvider: () -> Boolean
) : BroadcastReceiver() {

    private var lastReportedLevel: Int = -1

    override fun onReceive(context: Context, intent: Intent?) {
        if (!isEnabledProvider()) return
        if (intent?.action != VOLUME_CHANGED_ACTION) return

        val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, AudioManager.STREAM_MUSIC)
        if (streamType != AudioManager.STREAM_MUSIC && streamType != AudioManager.STREAM_RING) return

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = audioManager.getStreamVolume(streamType)
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)

        if (current == lastReportedLevel) return
        lastReportedLevel = current

        val label = if (streamType == AudioManager.STREAM_RING) "Dering" else "Media"
        coordinator.onVolumeChanged(
            IslandEvent.Volume(
                level = current,
                maxLevel = max,
                isMuted = current == 0,
                streamLabel = label
            )
        )
    }

    fun register(context: Context) {
        val filter = IntentFilter(VOLUME_CHANGED_ACTION)
        ContextCompat.registerReceiver(
            context,
            this,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    fun unregister(context: Context) {
        runCatching { context.unregisterReceiver(this) }
    }

    companion object {
        const val VOLUME_CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    }
}
