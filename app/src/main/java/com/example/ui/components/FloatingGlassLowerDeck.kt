package com.example.ui.components

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.IslandTab
import com.example.ui.island.LiquidGlassShader
import com.example.ui.theme.MonoWhite

private data class DeckItem(
    val tab: IslandTab,
    val label: String,
    @DrawableRes val iconRes: Int,
    val tag: String
)

private val DeckItems = listOf(
    DeckItem(IslandTab.STUDIO, "Studio", R.drawable.ic_zoldynamic_studio, "tab_studio"),
    DeckItem(IslandTab.LAYOUT, "Layout", R.drawable.ic_zoldynamic_layout, "tab_layout"),
    DeckItem(IslandTab.THEME, "Tema", R.drawable.ic_zoldynamic_theme, "tab_theme")
)

/**
 * iOS 26 / App Store-inspired floating crystal-clear Liquid Glass lower deck.
 * Matches the reference pill aesthetic: clear refractive glass capsule with bright
 * specular rim, icon-above-label vertical tabs, and curved liquid selector pill.
 */
@Composable
fun FloatingGlassLowerDeck(
    selectedTab: IslandTab,
    onSelectTab: (IslandTab) -> Unit,
    onDeckPositioned: (LayoutCoordinates) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedIndex = DeckItems.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .height(68.dp)
                .onGloballyPositioned(onDeckPositioned)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.65f),
                    spotColor = Color.Black.copy(alpha = 0.75f)
                )
                .clip(CircleShape)
                .drawBehind {
                    val cornerPx = size.height * 0.5f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val shader = LiquidGlassShader.createGlassSurfaceShader(
                            widthPx = size.width,
                            heightPx = size.height,
                            cornerRadiusPx = cornerPx,
                            tintColor = Color(0xFFFFFFFF),
                            clarityAlpha = 0.24f,
                            refractionStrength = 0.80f,
                            borderGlowAlpha = 0.78f,
                            causticShimmer = 0.62f,
                            ripplePhase = 0.6f,
                            pulseProgress = 0f
                        )
                        drawRoundRect(
                            brush = ShaderBrush(shader),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                    } else {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x34FFFFFF),
                                    Color(0x2208080A),
                                    Color(0x40050507)
                                )
                            ),
                            cornerRadius = CornerRadius(cornerPx, cornerPx)
                        )
                    }
                }
                .border(
                    width = 1.25.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.45f)
                        ),
                        start = Offset.Zero,
                        end = Offset(900f, 180f)
                    ),
                    shape = CircleShape
                )
                .padding(5.dp)
        ) {
            val itemWidth = maxWidth / DeckItems.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "deck_indicator_offset"
            )

            // Active convex liquid-glass pill indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.26f),
                                Color.White.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.18f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.52f),
                                Color.White.copy(alpha = 0.18f)
                            )
                        ),
                        shape = CircleShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeckItems.forEach { item ->
                    val isSelected = item.tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .testTag(item.tag)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = MonoWhite.copy(alpha = 0.18f)),
                                role = Role.Tab,
                                onClick = { onSelectTab(item.tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = item.label,
                                tint = MonoWhite.copy(alpha = if (isSelected) 1f else 0.74f),
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp
                                ),
                                color = MonoWhite.copy(alpha = if (isSelected) 1f else 0.74f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
