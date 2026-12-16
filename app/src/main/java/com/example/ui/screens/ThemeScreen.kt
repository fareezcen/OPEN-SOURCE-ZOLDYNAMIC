package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import com.example.model.PillExpansion
import com.example.model.PillThemeConfig
import com.example.model.PillThemePresets
import com.example.model.StudioBackdrop
import com.example.ui.components.MonoChipButton
import com.example.ui.components.MonoGlassCard
import com.example.ui.components.MonoSectionHeader
import com.example.ui.components.MonoSliderControl
import com.example.ui.components.MonoToggleRow
import com.example.ui.island.StudioPreviewStage
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoWhite
import kotlin.math.roundToInt

private data class TintSwatch(
    val id: String,
    val label: String,
    val argb: Long
)

private val TintSwatches = listOf(
    TintSwatch("clear", "Bening", 0xFFFFFFFFL),
    TintSwatch("obsidian", "Obsidian", 0xFF0A0A0CL),
    TintSwatch("aqua", "Air Biru", 0xFF9EDBFFL),
    TintSwatch("mint", "Embun", 0xFFA8F0D8L),
    TintSwatch("amber", "Kuning", 0xFFFFD89BL),
    TintSwatch("rose", "Mawar", 0xFFF7B8D4L)
)

@Composable
fun ThemeScreen(
    config: IslandConfig,
    event: IslandEvent,
    expansion: PillExpansion,
    backdrop: StudioBackdrop,
    ripplePulseTick: Int,
    onApplyTheme: (PillThemeConfig) -> Unit,
    onToggleExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = config.pillTheme

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Tema Liquid Glass",
                        style = MaterialTheme.typography.displaySmall,
                        color = MonoWhite
                    )
                    Text(
                        text = "UI aplikasi tetap hitam-putih; kustomisasi optik pill bebas sesuai selera",
                        style = MaterialTheme.typography.bodySmall,
                        color = MonoMuted
                    )
                }
            }

            item {
                StudioPreviewStage(
                    config = config,
                    event = event,
                    expansion = expansion,
                    backdrop = backdrop,
                    ripplePulseTick = ripplePulseTick,
                    onToggleExpand = onToggleExpand,
                    onPlayPause = onPlayPause,
                    onNextTrack = onNextTrack,
                    onPrevTrack = onPrevTrack,
                    onOpenNotification = onOpenNotification,
                    onDismissEvent = onDismissEvent,
                    onVolumeStep = onVolumeStep
                )
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Preset Kaca Cair",
                        subtitle = "Pilih karakter optik siap pakai untuk Dynamic Island"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presetLabels = mapOf(
                            "clear_water" to "Air Jernih",
                            "obsidian_glass" to "Obsidian",
                            "frost_pearl" to "Frost",
                            "aqua_crystal" to "Kristal Biru",
                            "midnight_ink" to "Tinta Malam"
                        )
                        PillThemePresets.all.forEach { preset ->
                            MonoChipButton(
                                label = presetLabels[preset.presetId] ?: preset.presetId,
                                selected = theme.presetId == preset.presetId,
                                iconRes = R.drawable.ic_zoldynamic_theme,
                                onClick = { onApplyTheme(preset) },
                                testTag = "preset_theme_${preset.presetId}"
                            )
                        }
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Warna & Kejernihan Lensa",
                        subtitle = "Pilih rona kaca cair serta tingkat transparansi latar"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintSwatches.forEach { swatch ->
                            val isSelected = theme.tintArgb == swatch.argb
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color(swatch.argb.toInt()))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) MonoWhite else MonoHairline,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onApplyTheme(
                                                theme.copy(
                                                    presetId = "custom",
                                                    tintArgb = swatch.argb
                                                )
                                            )
                                        }
                                        .testTag("swatch_${swatch.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        val checkTint = if (swatch.argb == 0xFF0A0A0CL) MonoWhite else MonoBlack
                                        Icon(
                                            painter = painterResource(R.drawable.ic_zoldynamic_check),
                                            contentDescription = swatch.label,
                                            tint = checkTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = swatch.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MonoWhite else MonoMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    MonoToggleRow(
                        iconRes = R.drawable.ic_zoldynamic_studio,
                        title = "Teks & Ikon Putih di Dalam Pill",
                        subtitle = if (theme.lightContentText) {
                            "Kontras tinggi putih untuk latar gelap atau bening"
                        } else {
                            "Kontras gelap untuk tema Frost terang"
                        },
                        checked = theme.lightContentText,
                        onCheckedChange = {
                            onApplyTheme(theme.copy(presetId = "custom", lightContentText = it))
                        },
                        testTag = "toggle_light_pill_content"
                    )
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Parameter Optik Air",
                        subtitle = "Atur refraksi riak air, transparansi, dan kilau tepi meniskus"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoSliderControl(
                        label = "Kepadatan Tint Kaca",
                        valueText = "${(theme.clarityAlpha * 100).roundToInt()}%",
                        value = theme.clarityAlpha,
                        valueRange = 0.02f..0.70f,
                        onValueChange = {
                            onApplyTheme(theme.copy(presetId = "custom", clarityAlpha = it))
                        },
                        testTag = "slider_clarity_alpha"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Kekuatan Riak Air",
                        valueText = "${(theme.refractionStrength * 100).roundToInt()}%",
                        value = theme.refractionStrength,
                        valueRange = 0f..1f,
                        onValueChange = {
                            onApplyTheme(theme.copy(presetId = "custom", refractionStrength = it))
                        },
                        testTag = "slider_refraction"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Kilau Tepi Meniskus",
                        valueText = "${(theme.borderGlowAlpha * 100).roundToInt()}%",
                        value = theme.borderGlowAlpha,
                        valueRange = 0.08f..0.95f,
                        onValueChange = {
                            onApplyTheme(theme.copy(presetId = "custom", borderGlowAlpha = it))
                        },
                        testTag = "slider_border_glow"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Kilau Kaustik Bawah Air",
                        valueText = "${(theme.causticShimmer * 100).roundToInt()}%",
                        value = theme.causticShimmer,
                        valueRange = 0f..1f,
                        onValueChange = {
                            onApplyTheme(theme.copy(presetId = "custom", causticShimmer = it))
                        },
                        testTag = "slider_caustic_shimmer"
                    )
                }
            }
        }
    }
}
