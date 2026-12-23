package com.daysdots.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.ui.theme.LocalGlassPalette

enum class AppTab {
    HOME,
    CREATE,
    SETTINGS
}

/**
 * Fast, lightweight Material 3 Expressive floating bottom navigation bar.
 * 3 sections: Home, larger elevated center Create button, and Settings.
 * Resizes instantaneously via [scale] with zero GPU lag.
 */
@Composable
fun GlossyBottomNavBar(
    activeTab: AppTab,
    scale: Float,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val s = scale.coerceIn(0.82f, 1.28f)

    val barHeight = (64f * s).dp
    val cornerRadius = (32f * s).dp
    val pillShape = RoundedCornerShape(cornerRadius)
    val createSize = (58f * s).dp
    val createShape = RoundedCornerShape((20f * s).dp)
    val createLift = (-12f * s).dp
    val maxBarWidth = (360f * s).dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxBarWidth)
                .height(barHeight + 14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = pillShape,
                color = palette.navContainer,
                tonalElevation = 6.dp,
                shadowElevation = if (palette.isDark) 6.dp else 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .border(1.dp, palette.outline, pillShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = (10f * s).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavPillItem(
                        icon = Icons.Rounded.Home,
                        label = "Home",
                        selected = activeTab == AppTab.HOME,
                        scale = s,
                        onClick = { onSelectTab(AppTab.HOME) },
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.size(createSize + (14f * s).dp))

                    NavPillItem(
                        icon = Icons.Rounded.Settings,
                        label = "Settings",
                        selected = activeTab == AppTab.SETTINGS,
                        scale = s,
                        onClick = { onSelectTab(AppTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Larger center Material 3 Expressive FAB-style Create button
            val isCreate = activeTab == AppTab.CREATE
            Surface(
                shape = createShape,
                color = palette.accent,
                shadowElevation = if (isCreate) 8.dp else 5.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = createLift)
                    .size(createSize)
                    .border(
                        width = if (isCreate) 2.dp else 1.dp,
                        color = if (isCreate) palette.textPrimary.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.25f),
                        shape = createShape
                    )
                    .clip(createShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelectTab(AppTab.CREATE) }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create",
                        tint = palette.onAccent,
                        modifier = Modifier.size((30f * s).dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavPillItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val tint = if (selected) palette.onAccentContainer else palette.textSecondary
    val bg = if (selected) palette.accentContainer else Color.Transparent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height((46f * scale).dp)
            .clip(RoundedCornerShape((20f * scale).dp))
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size((21f * scale).dp)
        )
        Text(
            text = label,
            fontSize = (11f * scale.coerceAtMost(1.15f)).sp,
            lineHeight = (12f * scale.coerceAtMost(1.15f)).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1
        )
    }
}
