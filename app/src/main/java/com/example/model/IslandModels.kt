package com.example.model

import android.app.PendingIntent

enum class PowerMode {
    STANDARD,
    BATTERY_SAVER
}

enum class IslandTab {
    STUDIO,
    LAYOUT,
    THEME
}

enum class StudioBackdrop {
    LIQUID_MESH,
    MONOCHROME_GRID,
    DEEP_BLACK,
    PURE_WHITE
}

enum class PillExpansion {
    COLLAPSED,
    COMPACT_ACTIVITY,
    EXPANDED
}

enum class PillIdleStyle {
    ZOLDYNAMIC_TEXT,
    IPHONE_BLACK_BLOCK
}

data class PillThemeConfig(
    val presetId: String = "clear_water",
    val tintArgb: Long = 0xFFFFFFFFL,
    val clarityAlpha: Float = 0.08f,
    val refractionStrength: Float = 0.72f,
    val borderGlowAlpha: Float = 0.58f,
    val lightContentText: Boolean = true,
    val causticShimmer: Float = 0.45f
)

object PillThemePresets {
    val ClearWater = PillThemeConfig(
        presetId = "clear_water",
        tintArgb = 0xFFFFFFFFL,
        clarityAlpha = 0.22f,
        refractionStrength = 0.84f,
        borderGlowAlpha = 0.80f,
        lightContentText = true,
        causticShimmer = 0.68f
    )

    val ObsidianGlass = PillThemeConfig(
        presetId = "obsidian_glass",
        tintArgb = 0xFF0A0A0CL,
        clarityAlpha = 0.42f,
        refractionStrength = 0.62f,
        borderGlowAlpha = 0.36f,
        lightContentText = true,
        causticShimmer = 0.32f
    )

    val FrostPearl = PillThemeConfig(
        presetId = "frost_pearl",
        tintArgb = 0xFFF2F4F7L,
        clarityAlpha = 0.28f,
        refractionStrength = 0.54f,
        borderGlowAlpha = 0.72f,
        lightContentText = false,
        causticShimmer = 0.40f
    )

    val AquaCrystal = PillThemeConfig(
        presetId = "aqua_crystal",
        tintArgb = 0xFFB8E8FFL,
        clarityAlpha = 0.14f,
        refractionStrength = 0.86f,
        borderGlowAlpha = 0.68f,
        lightContentText = true,
        causticShimmer = 0.66f
    )

    val MidnightInk = PillThemeConfig(
        presetId = "midnight_ink",
        tintArgb = 0xFF141824L,
        clarityAlpha = 0.52f,
        refractionStrength = 0.68f,
        borderGlowAlpha = 0.44f,
        lightContentText = true,
        causticShimmer = 0.38f
    )

    val all: List<PillThemeConfig> = listOf(
        ClearWater,
        ObsidianGlass,
        FrostPearl,
        AquaCrystal,
        MidnightInk
    )
}

data class IslandConfig(
    val overlayEnabled: Boolean = false,
    val powerMode: PowerMode = PowerMode.STANDARD,
    val idleStyle: PillIdleStyle = PillIdleStyle.ZOLDYNAMIC_TEXT,
    val offsetXFraction: Float = 0f,
    val offsetYDp: Float = 12f,
    val widthDp: Float = 160f,
    val heightDp: Float = 38f,
    val cornerRadiusDp: Float = 24f,
    val detectMusic: Boolean = true,
    val detectNotifications: Boolean = true,
    val detectVolume: Boolean = true,
    val pillTheme: PillThemeConfig = PillThemePresets.ClearWater
)

sealed interface IslandEvent {
    data object Idle : IslandEvent

    data class Music(
        val title: String,
        val artist: String,
        val packageName: String? = null,
        val isPlaying: Boolean = true,
        val progress: Float = 0.38f,
        val isSimulated: Boolean = false
    ) : IslandEvent

    data class Notification(
        val id: String,
        val appName: String,
        val title: String,
        val body: String,
        val timestampMs: Long = System.currentTimeMillis(),
        val contentIntent: PendingIntent? = null,
        val isSimulated: Boolean = false
    ) : IslandEvent

    data class Volume(
        val level: Int,
        val maxLevel: Int,
        val isMuted: Boolean,
        val streamLabel: String = "Media"
    ) : IslandEvent
}

data class SystemPermissionsState(
    val canDrawOverlays: Boolean = false,
    val notificationAccessGranted: Boolean = false,
    val postNotificationsGranted: Boolean = true
)
