package com.daysdots.app.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.AppState
import com.daysdots.app.data.CountdownEvent
import com.daysdots.app.data.EventImageStore
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.PassedDotMode
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.data.ThemeMode
import com.daysdots.app.data.formatDisplay
import com.daysdots.app.ui.components.AppTab
import com.daysdots.app.ui.components.DotGridCanvas
import com.daysdots.app.ui.components.DotGridPreviewCard
import com.daysdots.app.ui.components.GlossyBottomNavBar
import com.daysdots.app.ui.theme.LocalGlassPalette

@Composable
fun MainScreen(
    state: AppState,
    selectedEventId: String?,
    initialHomeKind: ItemKind,
    onSelectEvent: (String) -> Unit,
    onSaveEvent: (CountdownEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetUseSystemColors: (Boolean) -> Unit,
    onSetCustomAppAccent: (Int) -> Unit,
    onCommitNavBarScale: (Float) -> Unit,
    onCommitWidgetBgOpacity: (Float) -> Unit,
    onCommitWidgetCornerRadius: (Int) -> Unit,
    onSetWidgetShowBorder: (Boolean) -> Unit,
    onSetWidgetDotGlow: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onPinWidget: (PreviewWidgetSize) -> Unit,
    onRefreshWidgetsNow: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current

    var activeTab by remember { mutableStateOf(AppTab.HOME) }
    var homeKind by remember(initialHomeKind) { mutableStateOf(initialHomeKind) }
    var editingEvent by remember { mutableStateOf<CountdownEvent?>(null) }
    var pendingDelete by remember { mutableStateOf<CountdownEvent?>(null) }

    var liveNavBarScale by remember(state.navBarScale) { mutableFloatStateOf(state.navBarScale) }
    val bottomInsetDp = ((liveNavBarScale * 64f) + 52f).toInt()

    fun tick() {
        if (state.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        when (activeTab) {
            AppTab.HOME -> HomeTabContent(
                state = state,
                activeKind = homeKind,
                selectedEventId = selectedEventId,
                bottomInsetPaddingDp = bottomInsetDp,
                onSwitchKind = {
                    tick()
                    homeKind = it
                },
                onSelectEvent = {
                    tick()
                    onSelectEvent(it)
                },
                onEditEvent = { evt ->
                    tick()
                    editingEvent = evt
                    homeKind = evt.kind
                    activeTab = AppTab.CREATE
                },
                onDeleteEvent = {
                    tick()
                    pendingDelete = it
                },
                onStartCreate = {
                    tick()
                    editingEvent = null
                    activeTab = AppTab.CREATE
                },
                onPinWidget = {
                    tick()
                    onPinWidget(it)
                }
            )

            AppTab.CREATE -> CreateScreen(
                appState = state,
                initialKind = editingEvent?.kind ?: homeKind,
                editingEvent = editingEvent,
                bottomInsetPaddingDp = bottomInsetDp,
                onCancel = {
                    tick()
                    editingEvent = null
                    activeTab = AppTab.HOME
                },
                onSave = { saved ->
                    tick()
                    onSaveEvent(saved)
                    homeKind = saved.kind
                    editingEvent = null
                    activeTab = AppTab.HOME
                }
            )

            AppTab.SETTINGS -> SettingsScreen(
                state = state,
                bottomInsetPaddingDp = bottomInsetDp,
                onLiveNavBarScalePreview = { liveNavBarScale = it },
                onSetThemeMode = {
                    tick()
                    onSetThemeMode(it)
                },
                onSetUseSystemColors = {
                    tick()
                    onSetUseSystemColors(it)
                },
                onSetCustomAppAccent = onSetCustomAppAccent,
                onCommitNavBarScale = onCommitNavBarScale,
                onCommitWidgetBgOpacity = onCommitWidgetBgOpacity,
                onCommitWidgetCornerRadius = onCommitWidgetCornerRadius,
                onSetWidgetShowBorder = {
                    tick()
                    onSetWidgetShowBorder(it)
                },
                onSetWidgetDotGlow = {
                    tick()
                    onSetWidgetDotGlow(it)
                },
                onSetHapticsEnabled = onSetHapticsEnabled,
                onRefreshWidgetsNow = {
                    tick()
                    onRefreshWidgetsNow()
                }
            )
        }

        GlossyBottomNavBar(
            activeTab = activeTab,
            scale = liveNavBarScale,
            onSelectTab = { next ->
                tick()
                if (next == AppTab.CREATE && activeTab != AppTab.CREATE) {
                    editingEvent = null
                }
                activeTab = next
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = palette.surfaceContainerHigh,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Delete \"${target.title}\"?") },
            text = { Text("Any home screen widget showing this item will switch to another entry.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEvent(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun HomeTabContent(
    state: AppState,
    activeKind: ItemKind,
    selectedEventId: String?,
    bottomInsetPaddingDp: Int,
    onSwitchKind: (ItemKind) -> Unit,
    onSelectEvent: (String) -> Unit,
    onEditEvent: (CountdownEvent) -> Unit,
    onDeleteEvent: (CountdownEvent) -> Unit,
    onStartCreate: () -> Unit,
    onPinWidget: (PreviewWidgetSize) -> Unit
) {
    val palette = LocalGlassPalette.current
    var previewSize by remember { mutableStateOf(PreviewWidgetSize.WIDE_4X2) }

    val filteredItems = remember(state.events, activeKind) {
        state.events.filter { it.kind == activeKind }
    }
    val selectedEvent = remember(filteredItems, selectedEventId) {
        filteredItems.firstOrNull { it.id == selectedEventId } ?: filteredItems.firstOrNull()
    }
    val selectedSnapshot = remember(selectedEvent) { selectedEvent?.snapshot() }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Dodget",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.7).sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Dot-grid Tasks & Event counters",
                                fontSize = 12.sp,
                                color = palette.textMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentContainer)
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${filteredItems.size} ${if (activeKind == ItemKind.EVENT_COUNTER) "Events" else "Tasks"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onAccentContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    KindSegmentedToggle(
                        selected = activeKind,
                        onSelect = onSwitchKind
                    )
                }
            }

            // Live Preview + Dedicated Pin Button BELOW the preview
            if (selectedSnapshot != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.outline, RoundedCornerShape(24.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "WIDGET PREVIEW",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                                color = palette.textMuted
                            )
                            Text(
                                text = "${previewSize.label} · ${previewSize.subtitle}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PreviewWidgetSize.entries.forEach { sz ->
                                SmallPill(
                                    label = sz.label,
                                    selected = previewSize == sz,
                                    onClick = { previewSize = sz }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        DotGridPreviewCard(
                            snapshot = selectedSnapshot,
                            size = previewSize,
                            appState = state
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        val summary = if (activeKind == ItemKind.EVENT_COUNTER) {
                            "${selectedSnapshot.event.eventCounterStyle.label} · Target ${selectedSnapshot.event.targetDate.formatDisplay()}"
                        } else if (selectedSnapshot.isCompactScaled) {
                            "${selectedSnapshot.totalDays}d → 100 compact dots"
                        } else {
                            "${selectedSnapshot.totalDots} exact dots · ${selectedSnapshot.passedDays} passed"
                        }
                        Text(
                            text = summary,
                            fontSize = 11.sp,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Dedicated Pin button directly under the widget preview
                        Button(
                            onClick = { onPinWidget(previewSize) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pin ${previewSize.label} to Home Screen",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (activeKind == ItemKind.EVENT_COUNTER) "YOUR EVENTS" else "YOUR TASKS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = palette.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            if (filteredItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.outline, RoundedCornerShape(22.dp))
                            .clickable(onClick = onStartCreate)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activeKind == ItemKind.EVENT_COUNTER) {
                                "Tap + to add your first Event."
                            } else {
                                "Tap + to add your first Task."
                            },
                            fontSize = 14.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                items(filteredItems, key = { it.id }) { event ->
                    HomeItemRow(
                        event = event,
                        selected = event.id == selectedEvent?.id,
                        enableGlow = state.widgetDotGlow,
                        onSelect = { onSelectEvent(event.id) },
                        onEdit = { onEditEvent(event) },
                        onDelete = { onDeleteEvent(event) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeItemRow(
    event: CountdownEvent,
    selected: Boolean,
    enableGlow: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val snapshot = remember(event) { event.snapshot() }
    val dotColor = Color(event.resolvedDotColor(palette.isDark))
    val isEvent = event.kind == ItemKind.EVENT_COUNTER
    val thumbBitmap = remember(event.eventImagePath) {
        EventImageStore.loadBitmap(event.eventImagePath)?.asImageBitmap()
    }
    val shape = RoundedCornerShape(22.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) palette.surfaceContainer else palette.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) dotColor.copy(alpha = 0.72f) else palette.outline,
                shape = shape
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 58.dp, height = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceContainerHigh)
        ) {
            when {
                thumbBitmap != null -> Image(
                    bitmap = thumbBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                isEvent && !event.eventShowDots -> Text(
                    text = event.eventEmoji.ifBlank { "📅" },
                    fontSize = 20.sp
                )
                else -> Box(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                    DotGridCanvas(
                        snapshot = snapshot,
                        enableGlow = enableGlow,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val prefix = if (isEvent && event.eventEmoji.isNotBlank()) "${event.eventEmoji} " else ""
            Text(
                text = "$prefix${event.title}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val sub = if (isEvent) {
                "${event.targetDate.formatDisplay()} · ${event.eventCounterStyle.shortLabel}"
            } else {
                val modeText = if (event.passedDotMode == PassedDotMode.REMOVE) "Remove" else "Dim"
                "${event.targetDate.formatDisplay()} · $modeText · ${event.dotShape.label}"
            }
            Text(
                text = sub,
                fontSize = 11.sp,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(end = 4.dp)
        ) {
            Text(
                text = snapshot.counterNumber,
                fontSize = if (snapshot.counterNumber.length > 5) 14.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1
            )
            Text(
                text = snapshot.counterCaption,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp,
                color = palette.textMuted,
                maxLines = 1
            )
        }

        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit",
                tint = palette.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete",
                tint = palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
