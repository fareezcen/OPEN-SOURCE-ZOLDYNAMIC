package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import com.example.model.PillExpansion
import com.example.model.PillIdleStyle
import com.example.model.PowerMode
import com.example.model.StudioBackdrop
import com.example.model.SystemPermissionsState
import com.example.ui.components.MonoChipButton
import com.example.ui.components.MonoGlassCard
import com.example.ui.components.MonoSectionHeader
import com.example.ui.components.MonoToggleRow
import com.example.ui.island.StudioPreviewStage
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoHairline
import com.example.ui.theme.MonoMuted
import com.example.ui.theme.MonoSurfaceElevated
import com.example.ui.theme.MonoWhite

@Composable
fun StudioScreen(
    config: IslandConfig,
    event: IslandEvent,
    expansion: PillExpansion,
    backdrop: StudioBackdrop,
    permissions: SystemPermissionsState,
    ripplePulseTick: Int,
    onSelectBackdrop: (StudioBackdrop) -> Unit,
    onSelectIdleStyle: (PillIdleStyle) -> Unit,
    onToggleExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit,
    onSimulateMusic: () -> Unit,
    onSimulateNotification: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestPostNotificationPermission: () -> Unit,
    onUpdateDetectors: (music: Boolean?, notif: Boolean?, volume: Boolean?) -> Unit,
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
                            text = "Zoldynamic",
                            style = MaterialTheme.typography.displaySmall,
                            color = MonoWhite
                        )
                        Text(
                            text = if (config.powerMode == PowerMode.STANDARD) {
                                "Liquid Glass • Mode Standar"
                            } else {
                                "Liquid Glass • Mode Hemat"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MonoMuted
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (config.overlayEnabled && permissions.canDrawOverlays) {
                            MonoWhite
                        } else {
                            MonoSurfaceElevated
                        },
                        border = BorderStroke(1.dp, MonoHairline)
                    ) {
                        Text(
                            text = if (config.overlayEnabled && permissions.canDrawOverlays) {
                                "AKTIF"
                            } else {
                                "SIAGA"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (config.overlayEnabled && permissions.canDrawOverlays) {
                                MonoBlack
                            } else {
                                MonoWhite
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Latar Uji Refraksi Air",
                        style = MaterialTheme.typography.labelMedium,
                        color = MonoMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoChipButton(
                            label = "Cahaya Cair",
                            selected = backdrop == StudioBackdrop.LIQUID_MESH,
                            onClick = { onSelectBackdrop(StudioBackdrop.LIQUID_MESH) },
                            testTag = "backdrop_liquid_mesh"
                        )
                        MonoChipButton(
                            label = "Grid Monokrom",
                            selected = backdrop == StudioBackdrop.MONOCHROME_GRID,
                            onClick = { onSelectBackdrop(StudioBackdrop.MONOCHROME_GRID) },
                            testTag = "backdrop_mono_grid"
                        )
                        MonoChipButton(
                            label = "Hitam Pekat",
                            selected = backdrop == StudioBackdrop.DEEP_BLACK,
                            onClick = { onSelectBackdrop(StudioBackdrop.DEEP_BLACK) },
                            testTag = "backdrop_deep_black"
                        )
                        MonoChipButton(
                            label = "Putih Bersih",
                            selected = backdrop == StudioBackdrop.PURE_WHITE,
                            onClick = { onSelectBackdrop(StudioBackdrop.PURE_WHITE) },
                            testTag = "backdrop_pure_white"
                        )
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Gaya Pill Standar (Idle)",
                        subtitle = "Pilih pill Liquid Glass bertuliskan Zoldynamic atau blok hitam ala iPhone"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoChipButton(
                            label = "Mode Zoldynamic",
                            selected = config.idleStyle == PillIdleStyle.ZOLDYNAMIC_TEXT,
                            iconRes = R.drawable.ic_zoldynamic_water,
                            onClick = { onSelectIdleStyle(PillIdleStyle.ZOLDYNAMIC_TEXT) },
                            testTag = "idle_style_zoldynamic",
                            modifier = Modifier.weight(1f)
                        )
                        MonoChipButton(
                            label = "Mode iPhone",
                            selected = config.idleStyle == PillIdleStyle.IPHONE_BLACK_BLOCK,
                            iconRes = R.drawable.ic_zoldynamic_studio,
                            onClick = { onSelectIdleStyle(PillIdleStyle.IPHONE_BLACK_BLOCK) },
                            testTag = "idle_style_iphone",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Uji Animasi Dynamic Island",
                        subtitle = "Simulasikan event musik, notifikasi, dan volume secara langsung"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MonoChipButton(
                            label = "Uji Musik",
                            selected = event is IslandEvent.Music,
                            iconRes = R.drawable.ic_zoldynamic_music,
                            onClick = onSimulateMusic,
                            testTag = "trigger_music_button"
                        )
                        MonoChipButton(
                            label = "Uji Notifikasi",
                            selected = event is IslandEvent.Notification,
                            iconRes = R.drawable.ic_zoldynamic_bell,
                            onClick = onSimulateNotification,
                            testTag = "trigger_notification_button"
                        )
                        MonoChipButton(
                            label = "Volume +",
                            selected = false,
                            iconRes = R.drawable.ic_zoldynamic_volume,
                            onClick = { onVolumeStep(1) },
                            testTag = "trigger_volume_up_button"
                        )
                        MonoChipButton(
                            label = "Volume -",
                            selected = false,
                            iconRes = R.drawable.ic_zoldynamic_mute,
                            onClick = { onVolumeStep(-1) },
                            testTag = "trigger_volume_down_button"
                        )
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Overlay Sistem & Izin",
                        subtitle = "Tampilkan Zoldynamic Liquid Glass di atas semua aplikasi"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoToggleRow(
                        iconRes = R.drawable.ic_zoldynamic_overlay,
                        title = "Aktifkan Overlay Sistem",
                        subtitle = if (permissions.canDrawOverlays) {
                            "Menampilkan pill melayang di seluruh layar"
                        } else {
                            "Perlu izin tampil di atas aplikasi lain"
                        },
                        checked = config.overlayEnabled && permissions.canDrawOverlays,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled && !permissions.canDrawOverlays) {
                                onRequestOverlayPermission()
                            } else {
                                onToggleOverlay(wantEnabled)
                            }
                        },
                        testTag = "master_overlay_switch"
                    )
                    HorizontalDivider(color = MonoHairline, modifier = Modifier.padding(vertical = 8.dp))

                    PermissionStatusRow(
                        iconRes = R.drawable.ic_zoldynamic_overlay,
                        title = "Izin Tampil di Atas Aplikasi",
                        granted = permissions.canDrawOverlays,
                        actionLabel = "Izinkan",
                        onClick = onRequestOverlayPermission,
                        testTag = "perm_overlay_row"
                    )
                    PermissionStatusRow(
                        iconRes = R.drawable.ic_zoldynamic_bell,
                        title = "Akses Notifikasi & Media",
                        granted = permissions.notificationAccessGranted,
                        actionLabel = "Aktifkan",
                        onClick = onRequestNotificationAccess,
                        testTag = "perm_notif_listener_row"
                    )
                    if (!permissions.postNotificationsGranted) {
                        PermissionStatusRow(
                            iconRes = R.drawable.ic_zoldynamic_water,
                            title = "Notifikasi Layanan Latar",
                            granted = false,
                            actionLabel = "Izinkan",
                            onClick = onRequestPostNotificationPermission,
                            testTag = "perm_post_notif_row"
                        )
                    }
                }
            }

            item {
                MonoGlassCard {
                    MonoSectionHeader(
                        title = "Detektor Aktivitas",
                        subtitle = "Pilih sinyal sistem yang ditampilkan ke Dynamic Island"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MonoToggleRow(
                        iconRes = R.drawable.ic_zoldynamic_music,
                        title = "Deteksi Musik Diputar",
                        subtitle = "Judul lagu, artis, dan tombol kontrol media",
                        checked = config.detectMusic,
                        onCheckedChange = { onUpdateDetectors(it, null, null) },
                        testTag = "detect_music_switch"
                    )
                    MonoToggleRow(
                        iconRes = R.drawable.ic_zoldynamic_bell,
                        title = "Deteksi Notifikasi Masuk",
                        subtitle = "Pratinjau pesan dan pintasan buka cepat",
                        checked = config.detectNotifications,
                        onCheckedChange = { onUpdateDetectors(null, it, null) },
                        testTag = "detect_notif_switch"
                    )
                    MonoToggleRow(
                        iconRes = R.drawable.ic_zoldynamic_volume,
                        title = "Deteksi Perubahan Volume",
                        subtitle = "Bar volume cair saat tombol volume ditekan",
                        checked = config.detectVolume,
                        onCheckedChange = { onUpdateDetectors(null, null, it) },
                        testTag = "detect_volume_switch"
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    @DrawableRes iconRes: Int,
    title: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = title,
            tint = MonoWhite.copy(alpha = if (granted) 1f else 0.72f),
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MonoWhite,
            modifier = Modifier.weight(1f)
        )
        if (granted) {
            Surface(
                shape = CircleShape,
                color = MonoWhite.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_zoldynamic_check),
                        contentDescription = "Aktif",
                        tint = MonoWhite,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MonoWhite
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = MonoWhite
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = MonoBlack
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_zoldynamic_chevron_right),
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
