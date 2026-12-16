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
import com.example.model.PowerMode
import com.example.model.StudioBackdrop
import com.example.ui.components.MonoChipButton
import com.example.ui.components.MonoGlassCard
import com.example.ui.components.MonoSectionHeader
import com.example.ui.components.MonoSliderControl
import com.example.ui.island.StudioPreviewStage
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoWhite
import kotlin.math.roundToInt

@Composable
fun LayoutScreen(
    config: IslandConfig,
    event: IslandEvent,
    expansion: PillExpansion,
    backdrop: StudioBackdrop,
    ripplePulseTick: Int,
    onSelectPowerMode: (PowerMode) -> Unit,
    onUpdateGeometry: (
        offsetXFraction: Float?,
        offsetYDp: Float?,
        widthDp: Float?,
        heightDp: Float?,
        cornerRadiusDp: Float?
    ) -> Unit,
    onResetGeometry: () -> Unit,
    onToggleExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Posisi & Daya",
                            style = MaterialTheme.typography.displaySmall,
                            color = MonoWhite
                        )
                        Text(
                            text = "Atur koordinat, ukuran pill, dan profil konsumsi daya",
                            style = MaterialTheme.typography.bodySmall,
                            color = MonoMuted
                        )
                    }
                    Surface(
                        onClick = onResetGeometry,
                        shape = CircleShape,
                        color = MonoSurfaceElevated,
                        border = BorderStroke(1.dp, MonoHairline),
                        modifier = Modifier.testTag("reset_geometry_button")
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = MonoWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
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
                        title = "Mode Konsumsi Daya",
                        subtitle = "Pilih keseimbangan antara animasi penuh atau efisiensi baterai"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PowerModeCard(
                            iconRes = R.drawable.ic_zoldynamic_power_std,
                            title = "Mode Standar",
                            description = "Animasi pegas 60fps, riak air hidup, dan refraksi responsif.",
                            selected = config.powerMode == PowerMode.STANDARD,
                            onClick = { onSelectPowerMode(PowerMode.STANDARD) },
                            testTag = "power_mode_standard",
                            modifier = Modifier.weight(1f)
                        )
                        PowerModeCard(
                            iconRes = R.drawable.ic_zoldynamic_power_eco,
                            title = "Mode Hemat",
                            description = "Lensa air jernih statis tanpa redraw berulang untuk hemat daya.",
                            selected = config.powerMode == PowerMode.BATTERY_SAVER,
                            onClick = { onSelectPowerMode(PowerMode.BATTERY_SAVER) },
                            testTag = "power_mode_saver",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Lokasi & Penjajaran Pill",
                        subtitle = "Sesuaikan agar presisi dengan kamera depan atau tepi atas layar"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoChipButton(
                            label = "Kiri",
                            selected = config.offsetXFraction < -0.15f,
                            onClick = { onUpdateGeometry(-0.24f, null, null, null, null) },
                            testTag = "preset_pos_left"
                        )
                        MonoChipButton(
                            label = "Tengah",
                            selected = config.offsetXFraction in -0.05f..0.05f,
                            onClick = { onUpdateGeometry(0f, null, null, null, null) },
                            testTag = "preset_pos_center"
                        )
                        MonoChipButton(
                            label = "Kanan",
                            selected = config.offsetXFraction > 0.15f,
                            onClick = { onUpdateGeometry(0.24f, null, null, null, null) },
                            testTag = "preset_pos_right"
                        )
                        MonoChipButton(
                            label = "Tepi Atas",
                            selected = config.offsetYDp <= 8f,
                            onClick = { onUpdateGeometry(null, 6f, null, null, null) },
                            testTag = "preset_pos_top"
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    MonoSliderControl(
                        label = "Geser Horizontal (X)",
                        valueText = "${(config.offsetXFraction * 100).roundToInt()}%",
                        value = config.offsetXFraction,
                        valueRange = -0.35f..0.35f,
                        onValueChange = { onUpdateGeometry(it, null, null, null, null) },
                        testTag = "slider_offset_x"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Jarak dari Atas (Y)",
                        valueText = "${config.offsetYDp.roundToInt()} dp",
                        value = config.offsetYDp,
                        valueRange = 2f..72f,
                        onValueChange = { onUpdateGeometry(null, it, null, null, null) },
                        testTag = "slider_offset_y"
                    )
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Dimensi Kapsul Pill",
                        subtitle = "Ubah panjang, tinggi, dan lengkungan sudut Dynamic Island"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    MonoSliderControl(
                        label = "Lebar Pill",
                        valueText = "${config.widthDp.roundToInt()} dp",
                        value = config.widthDp,
                        valueRange = 116f..244f,
                        onValueChange = { onUpdateGeometry(null, null, it, null, null) },
                        testTag = "slider_width"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Tinggi Pill",
                        valueText = "${config.heightDp.roundToInt()} dp",
                        value = config.heightDp,
                        valueRange = 30f..54f,
                        onValueChange = { onUpdateGeometry(null, null, null, it, null) },
                        testTag = "slider_height"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoSliderControl(
                        label = "Radius Sudut",
                        valueText = "${config.cornerRadiusDp.roundToInt()} dp",
                        value = config.cornerRadiusDp,
                        valueRange = 10f..28f,
                        onValueChange = { onUpdateGeometry(null, null, null, null, it) },
                        testTag = "slider_corner"
                    )
                }
            }
        }
    }
}

@Composable
private fun PowerModeCard(
    iconRes: Int,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) MonoWhite else MonoSurfaceElevated)
            .border(1.dp, if (selected) MonoWhite else MonoHairline, shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = title,
            tint = if (selected) MonoBlack else MonoWhite,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) MonoBlack else MonoWhite
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color(0xFF3A3A3C) else MonoMuted
        )
    }
}
