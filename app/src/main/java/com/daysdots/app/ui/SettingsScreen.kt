package com.daysdots.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.AppState
import com.daysdots.app.data.ThemeMode
import com.daysdots.app.ui.components.SimpleSlider
import com.daysdots.app.ui.components.squeezeClick
import com.daysdots.app.ui.theme.AppShape
import com.daysdots.app.ui.theme.LocalGlassPalette
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: AppState,
    bottomInsetPaddingDp: Int,
    onLiveNavBarScalePreview: (Float) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onCommitNavBarScale: (Float) -> Unit,
    onCommitWidgetBgOpacity: (Float) -> Unit,
    onCommitWidgetCornerRadius: (Int) -> Unit,
    onSetWidgetShowBorder: (Boolean) -> Unit,
    onSetWidgetDotGlow: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onRefreshWidgetsNow: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var localNavScale by remember(state.navBarScale) { mutableFloatStateOf(state.navBarScale) }
    var localOpacity by remember(state.widgetBgOpacity) { mutableFloatStateOf(state.widgetBgOpacity) }
    var localCorner by remember(state.widgetCornerRadiusDp) {
        mutableFloatStateOf(state.widgetCornerRadiusDp.toFloat())
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 18.dp,
                bottom = bottomInsetPaddingDp.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Settings",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                    color = palette.textPrimary
                )
            }

            // Grouped card: Appearance
            item {
                SettingsGroupLabel("Appearance")
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShape)
                        .background(palette.surface)
                        .border(1.dp, palette.contourBorder, AppShape)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            text = "Theme",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                CompactPill(
                                    label = mode.label,
                                    selected = state.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SettingsDivider()

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Nav bar size", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            Text("${(localNavScale * 100f).roundToInt()}%", fontSize = 13.sp, color = palette.textSecondary)
                        }
                        SimpleSlider(
                            value = localNavScale,
                            onValueChange = {
                                localNavScale = it
                                onLiveNavBarScalePreview(it)
                            },
                            onValueChangeFinished = { onCommitNavBarScale(localNavScale) },
                            valueRange = 0.84f..1.20f,
                            activeColor = palette.accent,
                            inactiveColor = palette.divider
                        )
                    }
                }
            }

            // Grouped card: Widgets
            item {
                SettingsGroupLabel("Widgets")
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShape)
                        .background(palette.surface)
                        .border(1.dp, palette.contourBorder, AppShape)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Opacity", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            Text("${(localOpacity * 100f).roundToInt()}%", fontSize = 13.sp, color = palette.textSecondary)
                        }
                        SimpleSlider(
                            value = localOpacity,
                            onValueChange = { localOpacity = it },
                            onValueChangeFinished = { onCommitWidgetBgOpacity(localOpacity) },
                            valueRange = 0.25f..1.0f,
                            activeColor = palette.accent,
                            inactiveColor = palette.divider
                        )
                    }

                    SettingsDivider()

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Corner radius", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
                            Text("${localCorner.roundToInt()} dp", fontSize = 13.sp, color = palette.textSecondary)
                        }
                        SimpleSlider(
                            value = localCorner,
                            onValueChange = { localCorner = it },
                            onValueChangeFinished = { onCommitWidgetCornerRadius(localCorner.roundToInt()) },
                            valueRange = 12f..32f,
                            activeColor = palette.accent,
                            inactiveColor = palette.divider
                        )
                    }

                    SettingsDivider()
                    SettingsSwitchRow("Border", state.widgetShowBorder, onSetWidgetShowBorder)
                    SettingsDivider()
                    SettingsSwitchRow("Dot glow", state.widgetDotGlow, onSetWidgetDotGlow)
                    SettingsDivider()
                    SettingsSwitchRow("Haptics", state.hapticsEnabled, onSetHapticsEnabled)
                }
            }

            // Simple Refresh button only
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(AppShape)
                        .background(palette.accent)
                        .squeezeClick(pressedScale = 0.96f, onClick = onRefreshWidgetsNow)
                ) {
                    Text(
                        text = "Refresh widgets",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    val palette = LocalGlassPalette.current
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = palette.textSecondary,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun SettingsDivider() {
    val palette = LocalGlassPalette.current
    HorizontalDivider(
        color = palette.divider,
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squeezeClick(pressedScale = 0.98f) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (palette.isDark) Color(0xFF3A3E47) else Color(0xFFD0D4DC),
                uncheckedBorderColor = Color.Transparent,
                checkedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
internal fun CompactPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(36.dp)
            .clip(AppShape)
            .background(if (selected) palette.accent else palette.surfaceMuted)
            .squeezeClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) palette.onAccent else palette.textSecondary,
            maxLines = 1
        )
    }
}
