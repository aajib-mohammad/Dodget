package com.daysdots.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.ui.theme.LocalGlassPalette

enum class NavSection(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TASKS("Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    EVENTS("Events", Icons.Rounded.DateRange, Icons.Outlined.DateRange),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

/**
 * ColorOS 17-style floating frosted bottom capsule navigation bar for phones.
 */
@Composable
fun ColorOsBottomNav(
    activeSection: NavSection,
    scale: Float,
    onSelect: (NavSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val s = scale.coerceIn(0.84f, 1.20f)
    val barHeight = (58f * s).dp
    val capsuleShape = RoundedCornerShape(barHeight / 2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = capsuleShape,
            color = palette.surfaceFrosted,
            shadowElevation = if (palette.isDark) 10.dp else 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = (320f * s).dp)
                .height(barHeight)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(palette.contourTop, palette.contourBorder)
                    ),
                    shape = capsuleShape
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavSection.entries.forEach { section ->
                    NavRailOrBarItem(
                        section = section,
                        selected = activeSection == section,
                        scale = s,
                        onClick = { onSelect(section) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/**
 * ColorOS 17-style left vertical navigation rail for tablets (>= 600dp width).
 */
@Composable
fun ColorOsSideRail(
    activeSection: NavSection,
    scale: Float,
    onSelect: (NavSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val s = scale.coerceIn(0.84f, 1.20f)
    val railWidth = (80f * s).dp

    Row(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(palette.railBackground)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NavSection.entries.forEachIndexed { idx, section ->
                NavRailOrBarItem(
                    section = section,
                    selected = activeSection == section,
                    scale = s,
                    onClick = { onSelect(section) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((60f * s).dp)
                )
                if (idx != NavSection.entries.lastIndex) {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(palette.divider)
        )
    }
}

@Composable
private fun NavRailOrBarItem(
    section: NavSection,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val tint by animateColorAsState(
        targetValue = if (selected) palette.textPrimary else palette.textMuted,
        animationSpec = tween(160),
        label = "navItemTint"
    )
    val iconSize = (21f * scale.coerceAtMost(1.12f)).dp
    val textSize = (10.5f * scale.coerceAtMost(1.12f)).sp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .squeezeClick(pressedScale = 0.90f, onClick = onClick)
    ) {
        Icon(
            imageVector = if (selected) section.selectedIcon else section.unselectedIcon,
            contentDescription = section.label,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = section.label,
            fontSize = textSize,
            lineHeight = (12f * scale.coerceAtMost(1.12f)).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * Clean ColorOS 17 circular floating '+' action button using the system accent color.
 */
@Composable
fun ColorOsFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 52
) {
    val palette = LocalGlassPalette.current
    Surface(
        shape = CircleShape,
        color = palette.accent,
        shadowElevation = 6.dp,
        modifier = modifier
            .size(sizeDp.dp)
            .border(1.dp, palette.contourTop.copy(alpha = 0.35f), CircleShape)
            .squeezeClick(pressedScale = 0.91f, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "New",
                tint = palette.onAccent,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
