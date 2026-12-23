package com.daysdots.app.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.APP_ACCENT_SWATCHES
import com.daysdots.app.data.AppState
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.data.ThemeMode
import com.daysdots.app.ui.components.CustomColorPicker
import com.daysdots.app.ui.components.DotGridPreviewCard
import com.daysdots.app.ui.components.SimpleSlider
import com.daysdots.app.ui.theme.LocalGlassPalette
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: AppState,
    bottomInsetPaddingDp: Int,
    onLiveNavBarScalePreview: (Float) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUseSystemColors: (Boolean) -> Unit,
    onSetCustomAppAccent: (Int) -> Unit,
    onCommitNavBarScale: (Float) -> Unit,
    onCommitWidgetBgOpacity: (Float) -> Unit,
    onCommitWidgetCornerRadius: (Int) -> Unit,
    onSetWidgetShowBorder: (Boolean) -> Unit,
    onSetWidgetDotGlow: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onRefreshWidgetsNow: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var showCustomAppColor by remember { mutableStateOf(false) }

    var localNavScale by remember(state.navBarScale) { mutableFloatStateOf(state.navBarScale) }
    var localOpacity by remember(state.widgetBgOpacity) { mutableFloatStateOf(state.widgetBgOpacity) }
    var localCorner by remember(state.widgetCornerRadiusDp) {
        mutableFloatStateOf(state.widgetCornerRadiusDp.toFloat())
    }

    val sampleEvent = remember(state.events) { state.events.firstOrNull() }
    val sampleSnapshot = remember(sampleEvent) { sampleEvent?.snapshot() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = bottomInsetPaddingDp.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Settings",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Appearance, colors & navigation bar",
                        fontSize = 12.sp,
                        color = palette.textMuted
                    )
                }
            }

            // App Theme & System Color Adaptation
            item {
                GlassSectionCard(title = "App Theme & Colors") {
                    FieldCaption("Theme mode")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            ChoicePill(
                                label = mode.label,
                                selected = state.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    ToggleRow(
                        label = "Adapt to system colors",
                        subtitle = "Buttons, tiles, and bottom bar match your wallpaper palette",
                        checked = state.useSystemColors,
                        onCheckedChange = onSetUseSystemColors
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Column(modifier = Modifier.alpha(if (state.useSystemColors) 0.58f else 1f)) {
                        FieldCaption(
                            if (state.useSystemColors) {
                                "Custom app accent (tap a swatch to override)"
                            } else {
                                "Custom app accent color"
                            }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            APP_ACCENT_SWATCHES.forEach { (argb, label) ->
                                val selected = !state.useSystemColors && state.customAppAccentArgb == argb
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) palette.accentContainer else Color.Transparent)
                                        .border(
                                            width = if (selected) 1.dp else 0.dp,
                                            color = if (selected) palette.accent else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onSetUseSystemColors(false)
                                            onSetCustomAppAccent(argb)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(1.dp, palette.outline, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        color = if (selected) palette.textPrimary else palette.textMuted
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = {
                                if (state.useSystemColors) onSetUseSystemColors(false)
                                showCustomAppColor = !showCustomAppColor
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (showCustomAppColor) "Hide Custom Color Picker" else "Pick Any Custom App Color",
                                color = palette.textPrimary,
                                fontSize = 13.sp
                            )
                        }

                        if (showCustomAppColor && !state.useSystemColors) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CustomColorPicker(
                                initialColorArgb = state.customAppAccentArgb,
                                label = "App Accent",
                                onColorCommitted = onSetCustomAppAccent
                            )
                        }
                    }
                }
            }

            // Resizable Navigation Bar
            item {
                GlassSectionCard(title = "Navigation Bar Size") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bar & button scale",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${(localNavScale * 100f).roundToInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                    SimpleSlider(
                        value = localNavScale,
                        onValueChange = {
                            localNavScale = it
                            onLiveNavBarScalePreview(it)
                        },
                        onValueChangeFinished = {
                            onCommitNavBarScale(localNavScale)
                        },
                        valueRange = 0.82f..1.28f,
                        activeColor = palette.accent,
                        inactiveColor = palette.outline
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.86f to "Compact", 1.0f to "Default", 1.20f to "Large").forEach { (preset, label) ->
                            ChoicePill(
                                label = label,
                                selected = abs(localNavScale - preset) < 0.04f,
                                onClick = {
                                    localNavScale = preset
                                    onLiveNavBarScalePreview(preset)
                                    onCommitNavBarScale(preset)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Widget Appearance
            item {
                GlassSectionCard(title = "Widget Tile Appearance") {
                    if (sampleSnapshot != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DotGridPreviewCard(
                                snapshot = sampleSnapshot,
                                size = PreviewWidgetSize.WIDE_4X2,
                                appState = state,
                                overrideOpacity = localOpacity,
                                overrideCornerDp = localCorner.roundToInt()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Card opacity", fontSize = 14.sp, color = palette.textPrimary)
                        Text(
                            "${(localOpacity * 100f).roundToInt()}%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                    SimpleSlider(
                        value = localOpacity,
                        onValueChange = { localOpacity = it },
                        onValueChangeFinished = { onCommitWidgetBgOpacity(localOpacity) },
                        valueRange = 0.25f..1.0f,
                        activeColor = palette.accent,
                        inactiveColor = palette.outline
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Corner radius", fontSize = 14.sp, color = palette.textPrimary)
                        Text(
                            "${localCorner.roundToInt()} dp",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                    SimpleSlider(
                        value = localCorner,
                        onValueChange = { localCorner = it },
                        onValueChangeFinished = { onCommitWidgetCornerRadius(localCorner.roundToInt()) },
                        valueRange = 12f..34f,
                        activeColor = palette.accent,
                        inactiveColor = palette.outline
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    ToggleRow(
                        label = "Subtle hairline border",
                        checked = state.widgetShowBorder,
                        onCheckedChange = onSetWidgetShowBorder
                    )
                    ToggleRow(
                        label = "Dot glow (dark cards)",
                        checked = state.widgetDotGlow,
                        onCheckedChange = onSetWidgetDotGlow
                    )
                    ToggleRow(
                        label = "Touch haptics",
                        checked = state.hapticsEnabled,
                        onCheckedChange = onSetHapticsEnabled
                    )
                }
            }

            // Simple Refresh button only (no Midnight sync tile, battery info, or sizes info)
            item {
                Button(
                    onClick = onRefreshWidgetsNow,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Refresh Widgets",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
