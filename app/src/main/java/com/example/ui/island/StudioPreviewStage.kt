package com.example.ui.island

import android.os.Build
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandConfig
import com.example.model.IslandEvent
import com.example.model.PillExpansion
import com.example.model.PillIdleStyle
import com.example.model.PowerMode
import com.example.model.StudioBackdrop
import com.example.ui.theme.MonoHairline
import kotlin.math.PI
import kotlin.math.roundToInt

/**
 * Interactive preview stage that places real high-contrast wallpaper layers behind
 * the Dynamic Island pill and applies the AGSL clear-water lens shader directly to
 * the underlying backdrop so the pill genuinely refracts whatever sits behind it.
 */
@Composable
fun StudioPreviewStage(
    config: IslandConfig,
    event: IslandEvent,
    expansion: PillExpansion,
    backdrop: StudioBackdrop,
    ripplePulseTick: Int,
    onToggleExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenNotification: () -> Unit,
    onDismissEvent: () -> Unit,
    onVolumeStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var stageWidthPx by remember { mutableIntStateOf(0) }
    var stageHeightPx by remember { mutableIntStateOf(0) }

    val isStandard = config.powerMode == PowerMode.STANDARD
    val theme = config.pillTheme

    // Match the animated pill dimensions so the AGSL shader lens tracks every morph smoothly
    val maxExpandedDp = 312.dp
    val targetWidth = when (expansion) {
        PillExpansion.COLLAPSED -> config.widthDp.dp
        PillExpansion.COMPACT_ACTIVITY -> when (event) {
            is IslandEvent.Idle -> config.widthDp.dp
            is IslandEvent.Music -> (config.widthDp + 64f).coerceAtMost(276f).dp
            is IslandEvent.Notification -> (config.widthDp + 96f).coerceAtMost(298f).dp
            is IslandEvent.Volume -> (config.widthDp + 58f).coerceAtMost(264f).dp
        }
        PillExpansion.EXPANDED -> maxExpandedDp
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

    val animSpecDp = if (isStandard) {
        spring<Dp>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    } else {
        tween(durationMillis = 150)
    }
    val animWidth by animateDpAsState(targetWidth, animSpecDp, label = "stage_pill_w")
    val animHeight by animateDpAsState(targetHeight, animSpecDp, label = "stage_pill_h")
    val animCorner by animateDpAsState(targetCorner, animSpecDp, label = "stage_pill_r")

    val infiniteTransition = rememberInfiniteTransition(label = "stage_water_phase")
    val ripplePhase by if (isStandard) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "stage_ripple_phase"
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
                    durationMillis = if (isStandard) 760 else 320,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val offsetXPx = (stageWidthPx * 0.42f * config.offsetXFraction).roundToInt()
    val offsetYPx = with(density) { config.offsetYDp.dp.toPx() }
    val pillWPx = with(density) { animWidth.toPx() }
    val pillHPx = with(density) { animHeight.toPx() }
    val pillRPx = with(density) { animCorner.toPx() }

    val stageShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(248.dp)
            .clip(stageShape)
            .border(1.dp, MonoHairline, stageShape)
            .onSizeChanged {
                stageWidthPx = it.width
                stageHeightPx = it.height
            }
    ) {
        // 1. Backdrop layer with real AGSL water-lens refraction directly under the pill
        val isOpaqueIphoneIdle = config.idleStyle == PillIdleStyle.IPHONE_BLACK_BLOCK &&
            event is IslandEvent.Idle &&
            expansion != PillExpansion.EXPANDED
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (!isOpaqueIphoneIdle &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        stageWidthPx > 0
                    ) {
                        val centerX = (stageWidthPx * 0.5f) + offsetXPx
                        val centerY = offsetYPx + (pillHPx * 0.5f)
                        renderEffect = LiquidGlassShader
                            .createWaterLensEffect(
                                pillCenterX = centerX,
                                pillCenterY = centerY,
                                pillWidthPx = pillWPx,
                                pillHeightPx = pillHPx,
                                cornerRadiusPx = pillRPx,
                                refractionStrength = theme.refractionStrength,
                                causticShimmer = theme.causticShimmer,
                                ripplePhase = ripplePhase,
                                pulseProgress = pulseAnim.value
                            )
                            .asComposeRenderEffect()
                    }
                }
        ) {
            BackdropContent(backdrop = backdrop)
        }

        // 2. The floating Liquid Glass Dynamic Island pill itself
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(x = offsetXPx, y = offsetYPx.roundToInt()) }
        ) {
            LiquidGlassIslandPill(
                config = config,
                event = event,
                expansion = expansion,
                ripplePulseTick = ripplePulseTick,
                onToggleExpand = onToggleExpand,
                onPlayPause = onPlayPause,
                onNextTrack = onNextTrack,
                onPrevTrack = onPrevTrack,
                onOpenNotification = onOpenNotification,
                onDismissEvent = onDismissEvent,
                onVolumeStep = onVolumeStep,
                maxExpandedWidth = maxExpandedDp
            )
        }

        // 3. Subtle corner readout badge showing real-time mode
        Surface(
            color = Color.Black.copy(alpha = 0.55f),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = "Ketuk pill untuk membuka • Geser posisi di tab Layout",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun BackdropContent(backdrop: StudioBackdrop) {
    when (backdrop) {
        StudioBackdrop.LIQUID_MESH -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0A0A0E),
                                Color(0xFF2B2D35),
                                Color(0xFF0E1015)
                            )
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(size.width * 0.42f, size.height * 0.18f),
                            radius = size.width * 0.48f
                        ),
                        center = Offset(size.width * 0.42f, size.height * 0.18f),
                        radius = size.width * 0.48f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF7FA6C9).copy(alpha = 0.42f), Color.Transparent),
                            center = Offset(size.width * 0.68f, size.height * 0.44f),
                            radius = size.width * 0.42f
                        ),
                        center = Offset(size.width * 0.68f, size.height * 0.44f),
                        radius = size.width * 0.42f
                    )
                }
                BackdropSampleTypography(lightInk = false)
            }
        }

        StudioBackdrop.MONOCHROME_GRID -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E0E10))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 22.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                        y += step
                    }
                }
                BackdropSampleTypography(lightInk = false)
            }
        }

        StudioBackdrop.DEEP_BLACK -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF040404))
            ) {
                BackdropSampleTypography(lightInk = false)
            }
        }

        StudioBackdrop.PURE_WHITE -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF4F4F6))
            ) {
                BackdropSampleTypography(lightInk = true)
            }
        }
    }
}

@Composable
private fun BackdropSampleTypography(lightInk: Boolean) {
    val ink = if (lightInk) Color(0xFF101012) else Color.White
    val cardFill = if (lightInk) Color(0x16000000) else Color(0x1EFFFFFF)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "09:41",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ink.copy(alpha = 0.85f)
                )
                Text(
                    text = "5G  100%",
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.85f)
                )
            }
            // High-contrast sample tiles right behind the Dynamic Island pill to showcase sharp water-lens refraction
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardFill),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "01 • Liquid Optics",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = 0.72f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(cardFill),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "02 • Still Water",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = 0.72f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "Latar Uji Kaca Cair",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = ink.copy(alpha = 0.88f)
            )
            Text(
                text = "Bagian tengah tetap bening dan tajam, sementara tepi kapsul membiaskan latar belakang.",
                style = MaterialTheme.typography.bodySmall,
                color = ink.copy(alpha = 0.60f)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}
