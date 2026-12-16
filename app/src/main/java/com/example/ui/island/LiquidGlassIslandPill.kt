package com.example.ui.island

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import com.example.model.PillExpansion
import com.example.model.PillIdleStyle
import com.example.model.PowerMode
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidGlassIslandPill(
    config: IslandConfig,
    event: IslandEvent,
    expansion: PillExpansion,
    ripplePulseTick: Int,
    onToggleExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxExpandedWidth: Dp = 328.dp
) {
    val isStandardMode = config.powerMode == PowerMode.STANDARD
    val theme = config.pillTheme
    val contentColor = if (theme.lightContentText) Color.White else Color(0xFF0B0B0D)
    val secondaryContentColor = contentColor.copy(alpha = 0.72f)

    val infiniteTransition = rememberInfiniteTransition(label = "liquid_glass_phase")
    val animatedPhase by if (isStandardMode) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "standing_wave"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.8f) }
    }

    val pulseAnim = remember { Animatable(0f) }
    LaunchedEffect(ripplePulseTick) {
        if (ripplePulseTick > 0) {
            pulseAnim.snapTo(0f)
            pulseAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (isStandardMode) 760 else 320,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val targetWidth = when (expansion) {
        PillExpansion.COLLAPSED -> config.widthDp.dp
        PillExpansion.COMPACT_ACTIVITY -> when (event) {
            is IslandEvent.Idle -> config.widthDp.dp
            is IslandEvent.Music -> (config.widthDp + 64f).coerceAtMost(276f).dp
            is IslandEvent.Notification -> (config.widthDp + 96f).coerceAtMost(298f).dp
            is IslandEvent.Volume -> (config.widthDp + 58f).coerceAtMost(264f).dp
        }
        PillExpansion.EXPANDED -> maxExpandedWidth
    }

    val targetHeight = when (expansion) {
        PillExpansion.COLLAPSED -> config.heightDp.dp
        PillExpansion.COMPACT_ACTIVITY -> when (event) {
            is IslandEvent.Idle -> config.heightDp.dp
            is IslandEvent.Music -> (config.heightDp + 4f).coerceAtLeast(42f).dp
            is IslandEvent.Notification -> (config.heightDp + 10f).coerceAtLeast(48f).dp
            is IslandEvent.Volume -> (config.heightDp + 2f).coerceAtLeast(40f).dp
        }
        PillExpansion.EXPANDED -> when (event) {
            is IslandEvent.Idle -> 112.dp
            is IslandEvent.Music -> 148.dp
            is IslandEvent.Notification -> 142.dp
            is IslandEvent.Volume -> 118.dp
        }
    }

    val targetCorner = if (expansion == PillExpansion.EXPANDED) {
        (config.cornerRadiusDp + 6f).coerceAtLeast(28f).dp
    } else {
        config.cornerRadiusDp.dp
    }

    val animSpecDp = if (isStandardMode) {
        spring<Dp>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    } else {
        tween(durationMillis = 150)
    }

    val animatedWidth by animateDpAsState(targetWidth, animationSpec = animSpecDp, label = "pill_w")
    val animatedHeight by animateDpAsState(targetHeight, animationSpec = animSpecDp, label = "pill_h")
    val animatedCorner by animateDpAsState(targetCorner, animationSpec = animSpecDp, label = "pill_r")

    val shape = RoundedCornerShape(animatedCorner)
    val tintColor = Color(theme.tintArgb.toInt())
    val isIphoneBlackIdle = config.idleStyle == PillIdleStyle.IPHONE_BLACK_BLOCK &&
        event is IslandEvent.Idle &&
        expansion != PillExpansion.EXPANDED
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .testTag("dynamic_island_pill")
            .shadow(
                elevation = if (isIphoneBlackIdle) 6.dp else 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .size(width = animatedWidth, height = animatedHeight)
            .clip(shape)
            .drawWithContent {
                val cornerPx = animatedCorner.toPx()
                val w = size.width
                val h = size.height
                val minDim = minOf(w, h)

                if (isIphoneBlackIdle) {
                    drawRoundRect(
                        color = Color.Black,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val surfaceShader = LiquidGlassShader.createGlassSurfaceShader(
                        widthPx = w,
                        heightPx = h,
                        cornerRadiusPx = cornerPx,
                        tintColor = tintColor,
                        clarityAlpha = theme.clarityAlpha,
                        refractionStrength = theme.refractionStrength,
                        borderGlowAlpha = theme.borderGlowAlpha,
                        causticShimmer = theme.causticShimmer,
                        ripplePhase = animatedPhase,
                        pulseProgress = pulseAnim.value
                    )
                    drawRoundRect(
                        brush = ShaderBrush(surfaceShader),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                } else {
                    // Layered 3D glass fallback on older APIs
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                tintColor.copy(alpha = (theme.clarityAlpha * 0.7f + 0.14f).coerceAtMost(0.85f)),
                                tintColor.copy(alpha = theme.clarityAlpha * 0.45f),
                                Color(0xFF0A0C10).copy(alpha = 0.38f)
                            )
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f * theme.causticShimmer),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.35f, h * 0.08f),
                            radius = w * 0.65f
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                }

                // Interactive tap/event water ripple ring
                val p = pulseAnim.value
                if (p > 0.01f && p < 0.99f && !isIphoneBlackIdle) {
                    val burstAlpha = (1f - p) * 0.36f * theme.refractionStrength
                    val radius = (minDim * 0.18f) + (w * 0.45f) * p
                    drawCircle(
                        color = Color.White.copy(alpha = burstAlpha),
                        radius = radius,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = (2.0f * (1f - p)).dp.toPx())
                    )
                }

                drawContent()

                // Outer luminous meniscus specular rim (or subtle dark hairline in iPhone black block mode)
                if (isIphoneBlackIdle) {
                    drawRoundRect(
                        color = Color(0xFF1F1F24),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.dp.toPx())
                    )
                } else {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = theme.borderGlowAlpha),
                                Color.White.copy(alpha = theme.borderGlowAlpha * 0.20f),
                                Color.White.copy(alpha = theme.borderGlowAlpha * 0.85f)
                            ),
                            start = Offset.Zero,
                            end = Offset(w, h)
                        ),
                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.22f)),
                onClick = onToggleExpand
            )
            .padding(
                horizontal = if (expansion == PillExpansion.EXPANDED) 16.dp else 12.dp,
                vertical = if (expansion == PillExpansion.EXPANDED) 12.dp else 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = Triple(event::class, expansion, Pair(event, config.idleStyle)),
            transitionSpec = {
                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            label = "pill_inner_content"
        ) { (_, currentExpansion, eventAndStyle) ->
            val currentEvent = eventAndStyle.first
            val currentIdleStyle = eventAndStyle.second
            when (currentExpansion) {
                PillExpansion.COLLAPSED,
                PillExpansion.COMPACT_ACTIVITY -> {
                    CompactIslandContent(
                        event = currentEvent,
                        idleStyle = currentIdleStyle,
                        contentColor = contentColor,
                        secondaryColor = secondaryContentColor,
                        animateWaveform = isStandardMode
                    )
                }
                PillExpansion.EXPANDED -> {
                    ExpandedIslandContent(
                        event = currentEvent,
                        powerMode = config.powerMode,
                        contentColor = contentColor,
                        secondaryColor = secondaryContentColor,
                        onPlayPause = onPlayPause,
                        onNextTrack = onNextTrack,
                        onPrevTrack = onPrevTrack,
                        onOpenNotification = onOpenNotification,
                        onDismissEvent = onDismissEvent,
                        onVolumeStep = onVolumeStep
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactIslandContent(
    event: IslandEvent,
    idleStyle: PillIdleStyle,
    contentColor: Color,
    secondaryColor: Color,
    animateWaveform: Boolean
) {
    when (event) {
        is IslandEvent.Idle -> {
            if (idleStyle == PillIdleStyle.IPHONE_BLACK_BLOCK) {
                // Pure iPhone-style solid black pill block without text or icons
                Spacer(modifier = Modifier.fillMaxSize())
            } else {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_zoldynamic_water),
                        contentDescription = "Liquid Glass Aktif",
                        tint = contentColor.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Zoldynamic",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                        color = contentColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.85f))
                    )
                }
            }
        }

        is IslandEvent.Music -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_zoldynamic_music),
                    contentDescription = "Musik Diputar",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                MiniWaveformBars(
                    color = contentColor,
                    isPlaying = event.isPlaying,
                    animate = animateWaveform
                )
            }
        }

        is IslandEvent.Notification -> {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_zoldynamic_bell),
                    contentDescription = "Notifikasi Baru",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = event.body,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        is IslandEvent.Volume -> {
            val fraction = (event.level.toFloat() / event.maxLevel.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(
                        if (event.isMuted) R.drawable.ic_zoldynamic_mute else R.drawable.ic_zoldynamic_volume
                    ),
                    contentDescription = "Volume",
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(contentColor)
                    )
                }
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun ExpandedIslandContent(
    event: IslandEvent,
    powerMode: PowerMode,
    contentColor: Color,
    secondaryColor: Color,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit
) {
    when (event) {
        is IslandEvent.Idle -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_water),
                            contentDescription = "Zoldynamic",
                            tint = contentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Zoldynamic Liquid Glass",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = contentColor
                            )
                            Text(
                                text = if (powerMode == PowerMode.STANDARD) {
                                    "Mode Standar • Siaga mendeteksi aktivitas"
                                } else {
                                    "Mode Hemat • Refraksi lensa statis"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = secondaryColor
                            )
                        }
                    }
                    IconButton(onClick = onDismissEvent) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_close),
                            contentDescription = "Tutup Island",
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(text = "Musik", contentColor = contentColor)
                    StatusBadge(text = "Notifikasi", contentColor = contentColor)
                    StatusBadge(text = "Volume", contentColor = contentColor)
                }
            }
        }

        is IslandEvent.Music -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = contentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_zoldynamic_music),
                                contentDescription = "Sampul Musik",
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = event.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismissEvent) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_close),
                            contentDescription = "Tutup Kontrol Musik",
                            tint = contentColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.2f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(event.progress.coerceIn(0.02f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(contentColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevTrack,
                        modifier = Modifier.testTag("island_prev_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_prev),
                            contentDescription = "Lagu Sebelumnya",
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier.testTag("island_play_pause_button")
                    ) {
                        Icon(
                            painter = painterResource(
                                if (event.isPlaying) R.drawable.ic_zoldynamic_pause else R.drawable.ic_zoldynamic_play
                            ),
                            contentDescription = if (event.isPlaying) "Jeda" else "Putar",
                            tint = contentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(
                        onClick = onNextTrack,
                        modifier = Modifier.testTag("island_next_button")
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_next),
                            contentDescription = "Lagu Berikutnya",
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        is IslandEvent.Notification -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = contentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_zoldynamic_bell),
                                contentDescription = "Notifikasi",
                                tint = contentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.appName,
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryColor,
                            maxLines = 1
                        )
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismissEvent) {
                        Icon(
                            painter = painterResource(R.drawable.ic_zoldynamic_close),
                            contentDescription = "Tutup Notifikasi",
                            tint = contentColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = event.body,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = contentColor.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenNotification,
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.18f),
                        modifier = Modifier.testTag("island_open_notification")
                    ) {
                        Text(
                            text = "Buka",
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        is IslandEvent.Volume -> {
            val fraction = (event.level.toFloat() / event.maxLevel.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                if (event.isMuted) R.drawable.ic_zoldynamic_mute else R.drawable.ic_zoldynamic_volume
                            ),
                            contentDescription = "Volume",
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Volume ${event.streamLabel}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = contentColor
                        )
                    }
                    Text(
                        text = "${(fraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { onVolumeStep(-1) },
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.16f)
                    ) {
                        Box(
                            modifier = Modifier.size(width = 48.dp, height = 34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("-", color = contentColor, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(contentColor.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(contentColor)
                        )
                    }

                    Surface(
                        onClick = { onVolumeStep(1) },
                        shape = CircleShape,
                        color = contentColor.copy(alpha = 0.16f)
                    ) {
                        Box(
                            modifier = Modifier.size(width = 48.dp, height = 34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = contentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniWaveformBars(
    color: Color,
    isPlaying: Boolean,
    animate: Boolean
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val wave by if (animate && isPlaying) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_tick"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    }

    Canvas(modifier = Modifier.size(width = 18.dp, height = 14.dp)) {
        val barWidth = 2.4.dp.toPx()
        val gap = 2.2.dp.toPx()
        for (i in 0 until 4) {
            val hFrac = if (!isPlaying) {
                0.28f
            } else {
                0.35f + 0.55f * ((sin(wave + i * 1.4f) + 1f) * 0.5f)
            }
            val barH = size.height * hFrac
            val x = i * (barWidth + gap)
            val y = (size.height - barH) * 0.5f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth * 0.5f, barWidth * 0.5f)
            )
        }
    }
}

@Composable
private fun StatusBadge(text: String, contentColor: Color) {
    Surface(
        shape = CircleShape,
        color = contentColor.copy(alpha = 0.14f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
