package com.daysdots.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.data.ThemeMode
import com.daysdots.app.data.formatCompact
import com.daysdots.app.ui.components.ColorOsBottomNav
import com.daysdots.app.ui.components.ColorOsFab
import com.daysdots.app.ui.components.ColorOsSideRail
import com.daysdots.app.ui.components.DotGridCanvas
import com.daysdots.app.ui.components.DotGridPreviewCard
import com.daysdots.app.ui.components.NavSection
import com.daysdots.app.ui.components.squeezeClick
import com.daysdots.app.ui.theme.AppShape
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
    onCommitNavBarScale: (Float) -> Unit,
    onCommitWidgetBgOpacity: (Float) -> Unit,
    onCommitWidgetCornerRadius: (Int) -> Unit,
    onSetWidgetShowBorder: (Boolean) -> Unit,
    onSetWidgetDotGlow: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onPinWidget: (PreviewWidgetSize, String) -> Unit,
    onRefreshWidgetsNow: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current

    var activeSection by remember(initialHomeKind) {
        mutableStateOf(
            if (initialHomeKind == ItemKind.EVENT_COUNTER) NavSection.EVENTS else NavSection.TASKS
        )
    }
    var showEditor by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CountdownEvent?>(null) }
    var pendingDelete by remember { mutableStateOf<CountdownEvent?>(null) }
    var liveNavBarScale by remember(state.navBarScale) { mutableFloatStateOf(state.navBarScale) }

    fun tick() {
        if (state.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val isTablet = maxWidth >= 600.dp
        val bottomInsetDp = if (isTablet) 92 else ((liveNavBarScale * 58f) + 92f).toInt()

        val activeKind = if (activeSection == NavSection.EVENTS) {
            ItemKind.EVENT_COUNTER
        } else {
            ItemKind.DOT_WIDGET
        }

        val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
            Box(modifier = contentMod) {
                if (showEditor) {
                    CreateScreen(
                        appState = state,
                        initialKind = editingEvent?.kind ?: activeKind,
                        editingEvent = editingEvent,
                        bottomInsetPaddingDp = if (isTablet) 28 else ((liveNavBarScale * 58f) + 36f).toInt(),
                        onCancel = {
                            tick()
                            showEditor = false
                            editingEvent = null
                        },
                        onSave = { saved ->
                            tick()
                            onSaveEvent(saved)
                            activeSection = if (saved.kind == ItemKind.EVENT_COUNTER) {
                                NavSection.EVENTS
                            } else {
                                NavSection.TASKS
                            }
                            showEditor = false
                            editingEvent = null
                        }
                    )
                } else {
                    AnimatedContent(
                        targetState = activeSection,
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        },
                        label = "sectionSwitch"
                    ) { section ->
                        when (section) {
                            NavSection.TASKS, NavSection.EVENTS -> {
                                val kind = if (section == NavSection.EVENTS) {
                                    ItemKind.EVENT_COUNTER
                                } else {
                                    ItemKind.DOT_WIDGET
                                }
                                ItemsListScreen(
                                    state = state,
                                    kind = kind,
                                    isTablet = isTablet,
                                    selectedEventId = selectedEventId,
                                    bottomInsetPaddingDp = bottomInsetDp,
                                    onSelectEvent = {
                                        tick()
                                        onSelectEvent(it)
                                    },
                                    onEditEvent = { evt ->
                                        tick()
                                        editingEvent = evt
                                        showEditor = true
                                    },
                                    onDeleteEvent = {
                                        tick()
                                        pendingDelete = it
                                    },
                                    onPinWidget = { size, eventId ->
                                        tick()
                                        onPinWidget(size, eventId)
                                    }
                                )
                            }

                            NavSection.SETTINGS -> SettingsScreen(
                                state = state,
                                bottomInsetPaddingDp = if (isTablet) 36 else ((liveNavBarScale * 58f) + 38f).toInt(),
                                onLiveNavBarScalePreview = { liveNavBarScale = it },
                                onSetThemeMode = {
                                    tick()
                                    onSetThemeMode(it)
                                },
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
                    }

                    // ColorOS 17 circular '+' FAB floating cleanly above bottom bar (phone) or bottom-center (tablet)
                    if (activeSection != NavSection.SETTINGS) {
                        ColorOsFab(
                            onClick = {
                                tick()
                                editingEvent = null
                                showEditor = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(
                                    bottom = if (isTablet) 24.dp else ((liveNavBarScale * 58f) + 24f).dp
                                )
                        )
                    }
                }
            }
        }

        if (isTablet) {
            // Device-oriented tablet layout: ColorOS left vertical rail
            Row(modifier = Modifier.fillMaxSize()) {
                ColorOsSideRail(
                    activeSection = activeSection,
                    scale = liveNavBarScale,
                    onSelect = { next ->
                        tick()
                        showEditor = false
                        editingEvent = null
                        activeSection = next
                    }
                )
                mainContent(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            // Phone layout: ColorOS floating frosted bottom capsule
            Box(modifier = Modifier.fillMaxSize()) {
                mainContent(Modifier.fillMaxSize())
                if (!showEditor) {
                    ColorOsBottomNav(
                        activeSection = activeSection,
                        scale = liveNavBarScale,
                        onSelect = { next ->
                            tick()
                            activeSection = next
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = AppShape,
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = { Text("Delete \"${target.title}\"?") },
            text = { Text("Placed widgets keep their own copy.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEvent(target.id)
                        pendingDelete = null
                    }
                ) { Text("Delete", color = palette.danger) }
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
private fun ItemsListScreen(
    state: AppState,
    kind: ItemKind,
    isTablet: Boolean,
    selectedEventId: String?,
    bottomInsetPaddingDp: Int,
    onSelectEvent: (String) -> Unit,
    onEditEvent: (CountdownEvent) -> Unit,
    onDeleteEvent: (CountdownEvent) -> Unit,
    onPinWidget: (PreviewWidgetSize, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var previewSize by remember { mutableStateOf(PreviewWidgetSize.WIDE_4X2) }

    val filtered = remember(state.events, kind) {
        state.events.filter { it.kind == kind }
    }
    val selectedEvent = remember(filtered, selectedEventId) {
        filtered.firstOrNull { it.id == selectedEventId } ?: filtered.firstOrNull()
    }
    val selectedSnapshot = remember(selectedEvent) { selectedEvent?.snapshot() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isTablet) 960.dp else 680.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = if (isTablet) 24.dp else 18.dp,
                end = if (isTablet) 24.dp else 18.dp,
                top = 18.dp,
                bottom = bottomInsetPaddingDp.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal ColorOS-style bold header only
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = kind.label,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${filtered.size}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textMuted
                    )
                }
            }

            // Preview card + dedicated Pin button directly under it
            if (selectedEvent != null && selectedSnapshot != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppShape)
                            .background(palette.surface)
                            .border(1.dp, palette.contourBorder, AppShape)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PreviewWidgetSize.entries.forEach { sz ->
                                CompactPill(
                                    label = sz.label,
                                    selected = previewSize == sz,
                                    onClick = { previewSize = sz }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        DotGridPreviewCard(
                            snapshot = selectedSnapshot,
                            size = previewSize,
                            appState = state
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(AppShape)
                                .background(palette.accent)
                                .squeezeClick(pressedScale = 0.96f) {
                                    onPinWidget(previewSize, selectedEvent.id)
                                }
                        ) {
                            Text(
                                text = "Pin ${previewSize.label}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onAccent
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppShape)
                            .background(palette.surface)
                            .border(1.dp, palette.contourBorder, AppShape)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (kind == ItemKind.EVENT_COUNTER) "No events yet" else "No tasks yet",
                            fontSize = 14.sp,
                            color = palette.textMuted
                        )
                    }
                }
            } else if (isTablet) {
                val pairs = filtered.chunked(2)
                items(pairs, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { item ->
                            ItemTileCard(
                                event = item,
                                selected = item.id == selectedEvent?.id,
                                enableGlow = state.widgetDotGlow,
                                onSelect = { onSelectEvent(item.id) },
                                onEdit = { onEditEvent(item) },
                                onDelete = { onDeleteEvent(item) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    ItemTileCard(
                        event = item,
                        selected = item.id == selectedEvent?.id,
                        enableGlow = state.widgetDotGlow,
                        onSelect = { onSelectEvent(item.id) },
                        onEdit = { onEditEvent(item) },
                        onDelete = { onDeleteEvent(item) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ItemTileCard(
    event: CountdownEvent,
    selected: Boolean,
    enableGlow: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val snapshot = remember(event) { event.snapshot() }
    val isEvent = event.kind == ItemKind.EVENT_COUNTER
    val thumb = remember(event.eventImagePath) {
        EventImageStore.loadBitmap(event.eventImagePath)?.asImageBitmap()
    }

    Row(
        modifier = modifier
            .clip(AppShape)
            .background(palette.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.accent else palette.contourBorder,
                shape = AppShape
            )
            .squeezeClick(pressedScale = 0.97f, onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 50.dp, height = 36.dp)
                .clip(AppShape)
                .background(palette.surfaceMuted)
        ) {
            when {
                thumb != null -> Image(
                    bitmap = thumb,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                isEvent && !event.eventShowDots -> Text(
                    text = event.eventEmoji.ifBlank { "📅" },
                    fontSize = 18.sp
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
            Text(
                text = event.targetDate.formatCompact(),
                fontSize = 12.sp,
                color = palette.textMuted,
                maxLines = 1
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(end = 6.dp)
        ) {
            Text(
                text = snapshot.counterNumber,
                fontSize = if (snapshot.counterNumber.length > 5) 14.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) palette.accent else palette.textPrimary,
                maxLines = 1
            )
            Text(
                text = snapshot.counterCaption,
                fontSize = 9.sp,
                color = palette.textMuted,
                maxLines = 1
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(AppShape)
                .squeezeClick(pressedScale = 0.86f, onClick = onEdit)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit",
                tint = palette.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(AppShape)
                .squeezeClick(pressedScale = 0.86f, onClick = onDelete)
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete",
                tint = palette.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
