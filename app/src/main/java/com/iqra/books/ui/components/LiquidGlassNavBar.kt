package com.iqra.books.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iqra.books.ui.i18n.IqraStrings
import com.iqra.books.ui.i18n.LocalIqraStrings
import com.iqra.books.ui.theme.LocalIqraColors
import com.iqra.books.ui.theme.MotionTokens
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur

enum class IqraTab(
    val route: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    DISCOVER(
        route = "discover",
        icon = Icons.Outlined.Explore,
        selectedIcon = Icons.Rounded.Explore,
    ),
    LIBRARY(
        route = "library",
        icon = Icons.Outlined.AutoStories,
        selectedIcon = Icons.Rounded.AutoStories,
    ),
    REVIEWS(
        route = "reviews",
        icon = Icons.Outlined.RateReview,
        selectedIcon = Icons.Rounded.RateReview,
    ),
    PROFILE(
        route = "profile",
        icon = Icons.Outlined.Person,
        selectedIcon = Icons.Rounded.Person,
    );

    fun label(strings: IqraStrings): String = when (this) {
        DISCOVER -> strings.navDiscover
        LIBRARY -> strings.navLibrary
        REVIEWS -> strings.navReviews
        PROFILE -> strings.navProfile
    }
}

@Composable
fun LiquidGlassNavBar(
    selectedTab: IqraTab,
    hazeState: HazeState,
    onSelectTab: (IqraTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalIqraColors.current
    val strings = LocalIqraStrings.current
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(32.dp)

    val rimBrush = remember(colors.glassBorder, colors.isDark) {
        Brush.verticalGradient(
            colors = listOf(
                colors.glassBorder.copy(alpha = if (colors.isDark) 0.55f else 0.9f),
                colors.glassBorder.copy(alpha = if (colors.isDark) 0.14f else 0.35f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (colors.isDark) 18.dp else 12.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.18f),
                )
                .clip(pillShape)
                .hazeBlur(input = HazeInput.Sources(hazeState))
                .background(
                    color = colors.surface.copy(alpha = if (colors.isDark) 0.56f else 0.72f),
                    shape = pillShape,
                )
                .border(
                    width = 1.dp,
                    brush = rimBrush,
                    shape = pillShape,
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IqraTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val itemScale by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0.94f,
                    animationSpec = MotionTokens.BouncyPillSpring,
                    label = "navItemScale_${tab.route}",
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) colors.accentMuted else Color.Transparent,
                    animationSpec = tween(MotionTokens.StandardDurationMs),
                    label = "navPillBg_${tab.route}",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accent else colors.textSecondary,
                    animationSpec = tween(MotionTokens.FastDurationMs),
                    label = "navContentColor_${tab.route}",
                )
                val itemShape = RoundedCornerShape(26.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                        }
                        .clip(itemShape)
                        .background(pillBg)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                        contentDescription = tab.label(strings),
                        tint = contentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = tab.label(strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
