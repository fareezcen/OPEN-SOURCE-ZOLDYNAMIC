package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.IslandConfig
import com.example.model.PillIdleStyle
import com.example.model.PillThemeConfig
import com.example.model.PillThemePresets
import com.example.model.PowerMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zoldynamic_preferences"
)

class IslandPreferencesRepository private constructor(private val context: Context) {

    private object Keys {
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val POWER_MODE = stringPreferencesKey("power_mode")
        val IDLE_STYLE = stringPreferencesKey("idle_style")
        val OFFSET_X_FRACTION = floatPreferencesKey("offset_x_fraction")
        val OFFSET_Y_DP = floatPreferencesKey("offset_y_dp")
        val WIDTH_DP = floatPreferencesKey("width_dp")
        val HEIGHT_DP = floatPreferencesKey("height_dp")
        val CORNER_RADIUS_DP = floatPreferencesKey("corner_radius_dp")
        val DETECT_MUSIC = booleanPreferencesKey("detect_music")
        val DETECT_NOTIFICATIONS = booleanPreferencesKey("detect_notifications")
        val DETECT_VOLUME = booleanPreferencesKey("detect_volume")

        val THEME_PRESET_ID = stringPreferencesKey("theme_preset_id")
        val THEME_TINT_ARGB = longPreferencesKey("theme_tint_argb")
        val THEME_CLARITY_ALPHA = floatPreferencesKey("theme_clarity_alpha")
        val THEME_REFRACTION_STRENGTH = floatPreferencesKey("theme_refraction_strength")
        val THEME_BORDER_GLOW_ALPHA = floatPreferencesKey("theme_border_glow_alpha")
        val THEME_LIGHT_CONTENT = booleanPreferencesKey("theme_light_content")
        val THEME_CAUSTIC_SHIMMER = floatPreferencesKey("theme_caustic_shimmer")
    }

    val configFlow: Flow<IslandConfig> = context.islandDataStore.data.map { prefs ->
        val powerMode = runCatching {
            PowerMode.valueOf(prefs[Keys.POWER_MODE] ?: PowerMode.STANDARD.name)
        }.getOrDefault(PowerMode.STANDARD)
        val idleStyle = runCatching {
            PillIdleStyle.valueOf(prefs[Keys.IDLE_STYLE] ?: PillIdleStyle.ZOLDYNAMIC_TEXT.name)
        }.getOrDefault(PillIdleStyle.ZOLDYNAMIC_TEXT)

        val defaultTheme = PillThemePresets.ClearWater
        IslandConfig(
            overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
            powerMode = powerMode,
            idleStyle = idleStyle,
            offsetXFraction = (prefs[Keys.OFFSET_X_FRACTION] ?: 0f).coerceIn(-0.35f, 0.35f),
            offsetYDp = (prefs[Keys.OFFSET_Y_DP] ?: 12f).coerceIn(2f, 80f),
            widthDp = (prefs[Keys.WIDTH_DP] ?: 160f).coerceIn(116f, 248f),
            heightDp = (prefs[Keys.HEIGHT_DP] ?: 38f).coerceIn(30f, 54f),
            cornerRadiusDp = (prefs[Keys.CORNER_RADIUS_DP] ?: 24f).coerceIn(10f, 30f),
            detectMusic = prefs[Keys.DETECT_MUSIC] ?: true,
            detectNotifications = prefs[Keys.DETECT_NOTIFICATIONS] ?: true,
            detectVolume = prefs[Keys.DETECT_VOLUME] ?: true,
            pillTheme = PillThemeConfig(
                presetId = prefs[Keys.THEME_PRESET_ID] ?: defaultTheme.presetId,
                tintArgb = prefs[Keys.THEME_TINT_ARGB] ?: defaultTheme.tintArgb,
                clarityAlpha = (prefs[Keys.THEME_CLARITY_ALPHA] ?: defaultTheme.clarityAlpha).coerceIn(0.02f, 0.72f),
                refractionStrength = (prefs[Keys.THEME_REFRACTION_STRENGTH] ?: defaultTheme.refractionStrength).coerceIn(0f, 1f),
                borderGlowAlpha = (prefs[Keys.THEME_BORDER_GLOW_ALPHA] ?: defaultTheme.borderGlowAlpha).coerceIn(0.08f, 0.95f),
                lightContentText = prefs[Keys.THEME_LIGHT_CONTENT] ?: defaultTheme.lightContentText,
                causticShimmer = (prefs[Keys.THEME_CAUSTIC_SHIMMER] ?: defaultTheme.causticShimmer).coerceIn(0f, 1f)
            )
        )
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        context.islandDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setPowerMode(mode: PowerMode) {
        context.islandDataStore.edit { it[Keys.POWER_MODE] = mode.name }
    }

    suspend fun setIdleStyle(style: PillIdleStyle) {
        context.islandDataStore.edit { it[Keys.IDLE_STYLE] = style.name }
    }

    suspend fun updateGeometry(
        offsetXFraction: Float? = null,
        offsetYDp: Float? = null,
        widthDp: Float? = null,
        heightDp: Float? = null,
        cornerRadiusDp: Float? = null
    ) {
        context.islandDataStore.edit { prefs ->
            offsetXFraction?.let { prefs[Keys.OFFSET_X_FRACTION] = it.coerceIn(-0.35f, 0.35f) }
            offsetYDp?.let { prefs[Keys.OFFSET_Y_DP] = it.coerceIn(2f, 80f) }
            widthDp?.let { prefs[Keys.WIDTH_DP] = it.coerceIn(116f, 248f) }
            heightDp?.let { prefs[Keys.HEIGHT_DP] = it.coerceIn(30f, 54f) }
            cornerRadiusDp?.let { prefs[Keys.CORNER_RADIUS_DP] = it.coerceIn(10f, 30f) }
        }
    }

    suspend fun updateDetectors(
        detectMusic: Boolean? = null,
        detectNotifications: Boolean? = null,
        detectVolume: Boolean? = null
    ) {
        context.islandDataStore.edit { prefs ->
            detectMusic?.let { prefs[Keys.DETECT_MUSIC] = it }
            detectNotifications?.let { prefs[Keys.DETECT_NOTIFICATIONS] = it }
            detectVolume?.let { prefs[Keys.DETECT_VOLUME] = it }
        }
    }

    suspend fun updatePillTheme(theme: PillThemeConfig) {
        context.islandDataStore.edit { prefs ->
            prefs[Keys.THEME_PRESET_ID] = theme.presetId
            prefs[Keys.THEME_TINT_ARGB] = theme.tintArgb
            prefs[Keys.THEME_CLARITY_ALPHA] = theme.clarityAlpha.coerceIn(0.02f, 0.72f)
            prefs[Keys.THEME_REFRACTION_STRENGTH] = theme.refractionStrength.coerceIn(0f, 1f)
            prefs[Keys.THEME_BORDER_GLOW_ALPHA] = theme.borderGlowAlpha.coerceIn(0.08f, 0.95f)
            prefs[Keys.THEME_LIGHT_CONTENT] = theme.lightContentText
            prefs[Keys.THEME_CAUSTIC_SHIMMER] = theme.causticShimmer.coerceIn(0f, 1f)
        }
    }

    suspend fun resetGeometryDefaults() {
        updateGeometry(
            offsetXFraction = 0f,
            offsetYDp = 12f,
            widthDp = 160f,
            heightDp = 38f,
            cornerRadiusDp = 24f
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: IslandPreferencesRepository? = null

        fun getInstance(context: Context): IslandPreferencesRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: IslandPreferencesRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
