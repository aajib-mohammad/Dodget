package com.daysdots.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysdots.app.data.AccentColor
import com.daysdots.app.data.AppState
import com.daysdots.app.data.CountdownEvent
import com.daysdots.app.data.CounterFormat
import com.daysdots.app.data.DotOrder
import com.daysdots.app.data.DotShape
import com.daysdots.app.data.EVENT_EMOJIS
import com.daysdots.app.data.EventCounterStyle
import com.daysdots.app.data.EventImageStore
import com.daysdots.app.data.GridDensityMode
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.PassedDotMode
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.data.WidgetBgPreset
import com.daysdots.app.data.formatDisplay
import com.daysdots.app.ui.components.CustomColorPicker
import com.daysdots.app.ui.components.DotGridPreviewCard
import com.daysdots.app.ui.components.SimpleSlider
import com.daysdots.app.ui.components.squeezeClick
import com.daysdots.app.ui.theme.AppShape
import com.daysdots.app.ui.theme.LocalGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.roundToInt

@Composable
fun CreateScreen(
    appState: AppState,
    initialKind: ItemKind,
    editingEvent: CountdownEvent?,
    bottomInsetPaddingDp: Int,
    onCancel: () -> Unit,
    onSave: (CountdownEvent) -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var kind by remember(editingEvent, initialKind) { mutableStateOf(editingEvent?.kind ?: initialKind) }
    var title by remember(editingEvent) { mutableStateOf(editingEvent?.title ?: "") }
    var startDate by remember(editingEvent) { mutableStateOf(editingEvent?.startDate ?: LocalDate.now()) }
    var targetDate by remember(editingEvent) {
        mutableStateOf(editingEvent?.targetDate ?: LocalDate.now().plusDays(60))
    }
    var passedDotMode by remember(editingEvent) { mutableStateOf(editingEvent?.passedDotMode ?: PassedDotMode.DIM) }
    var gridDensityMode by remember(editingEvent) { mutableStateOf(editingEvent?.gridDensityMode ?: GridDensityMode.EXACT) }
    var accentColor by remember(editingEvent) { mutableStateOf(editingEvent?.accentColor ?: AccentColor.ORANGE) }
    var customDotColorArgb by remember(editingEvent) { mutableIntStateOf(editingEvent?.customDotColorArgb ?: 0xFFFF8A3D.toInt()) }
    var bgPreset by remember(editingEvent) { mutableStateOf(editingEvent?.bgPreset ?: WidgetBgPreset.AUTO) }
    var customBgColorRgb by remember(editingEvent) { mutableIntStateOf(editingEvent?.customBgColorRgb ?: 0x1E2638) }
    var dotShape by remember(editingEvent) { mutableStateOf(editingEvent?.dotShape ?: DotShape.CIRCLE) }
    var dotOrder by remember(editingEvent) { mutableStateOf(editingEvent?.dotOrder ?: DotOrder.REMAINING_FIRST) }
    var counterFormat by remember(editingEvent) { mutableStateOf(editingEvent?.counterFormat ?: CounterFormat.DAYS_LEFT) }
    var showTitle by remember(editingEvent) { mutableStateOf(editingEvent?.showTitle ?: true) }
    var showTargetDate by remember(editingEvent) { mutableStateOf(editingEvent?.showTargetDate ?: true) }
    var showProgress by remember(editingEvent) { mutableStateOf(editingEvent?.showProgress ?: true) }
    var highlightTodayDot by remember(editingEvent) { mutableStateOf(editingEvent?.highlightTodayDot ?: true) }

    var eventSubtitle by remember(editingEvent) { mutableStateOf(editingEvent?.eventSubtitle ?: "") }
    var eventEmoji by remember(editingEvent) { mutableStateOf(editingEvent?.eventEmoji ?: "") }
    var eventCounterStyle by remember(editingEvent) {
        mutableStateOf(editingEvent?.eventCounterStyle ?: EventCounterStyle.BIG_DAYS)
    }
    var eventShowDots by remember(editingEvent) { mutableStateOf(editingEvent?.eventShowDots ?: true) }
    var eventDotWindowDays by remember(editingEvent) { mutableIntStateOf(editingEvent?.eventDotWindowDays ?: 60) }
    var eventImagePath by remember(editingEvent) { mutableStateOf(editingEvent?.eventImagePath) }
    var eventImageScrim by remember(editingEvent) { mutableFloatStateOf(editingEvent?.eventImageScrim ?: 0.48f) }
    var eventCountUpAfter by remember(editingEvent) { mutableStateOf(editingEvent?.eventCountUpAfter ?: true) }

    var previewSize by remember { mutableStateOf(PreviewWidgetSize.WIDE_4X2) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingTarget by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    EventImageStore.saveFromUri(context, uri)
                }
                if (savedPath != null) {
                    eventImagePath = savedPath
                    Toast.makeText(context, "Image set", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Couldn't load image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val isEvent = kind == ItemKind.EVENT_COUNTER
    val draftEvent = CountdownEvent(
        id = editingEvent?.id ?: "",
        title = title.ifBlank { if (isEvent) "Event" else "Task" },
        startDateIso = startDate.toString(),
        targetDateIso = targetDate.toString(),
        kind = kind,
        passedDotMode = passedDotMode,
        gridDensityMode = gridDensityMode,
        accentColor = accentColor,
        customDotColorArgb = if (accentColor == AccentColor.CUSTOM) customDotColorArgb else null,
        bgPreset = bgPreset,
        customBgColorRgb = if (bgPreset == WidgetBgPreset.CUSTOM) customBgColorRgb else null,
        dotShape = dotShape,
        dotOrder = dotOrder,
        counterFormat = counterFormat,
        showTitle = showTitle,
        showTargetDate = showTargetDate,
        showProgress = showProgress,
        highlightTodayDot = highlightTodayDot,
        eventSubtitle = eventSubtitle,
        eventEmoji = eventEmoji,
        eventCounterStyle = eventCounterStyle,
        eventShowDots = eventShowDots,
        eventDotWindowDays = eventDotWindowDays,
        eventImagePath = eventImagePath,
        eventImageScrim = eventImageScrim,
        eventCountUpAfter = eventCountUpAfter,
        createdAt = editingEvent?.createdAt ?: System.currentTimeMillis()
    )
    val draftSnapshot = remember(draftEvent) { draftEvent.snapshot() }
    val isValid = title.isNotBlank() && (isEvent || !targetDate.isBefore(startDate))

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            editingEvent != null -> "Edit"
                            isEvent -> "New event"
                            else -> "New task"
                        },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        color = palette.textPrimary
                    )
                    TextButton(onClick = onCancel) {
                        Text("Cancel", color = palette.textSecondary)
                    }
                }
            }

            // Tasks | Events switch
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShape)
                        .background(palette.surfaceMuted)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ItemKind.entries.forEach { item ->
                        val active = kind == item
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(AppShape)
                                .background(if (active) palette.surface else Color.Transparent)
                                .squeezeClick(pressedScale = 0.96f) { kind = item }
                        ) {
                            Text(
                                text = item.label,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) palette.textPrimary else palette.textMuted
                            )
                        }
                    }
                }
            }

            // Preview card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppShape)
                        .background(palette.surface)
                        .border(1.dp, palette.contourBorder, AppShape)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            PreviewWidgetSize.SMALL_2X2,
                            PreviewWidgetSize.WIDE_4X2,
                            PreviewWidgetSize.TALL_2X4,
                            PreviewWidgetSize.PANO_6X2,
                            PreviewWidgetSize.ULTRA_8X2,
                            PreviewWidgetSize.CINEMA_10X2
                        ).forEach { sz ->
                            CompactPill(sz.label, previewSize == sz, { previewSize = sz })
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    DotGridPreviewCard(
                        snapshot = draftSnapshot,
                        size = previewSize,
                        appState = appState
                    )
                }
            }

            // Core fields
            item {
                EditorCard {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 28) title = it },
                        placeholder = { Text("Title", color = palette.textMuted) },
                        singleLine = true,
                        shape = AppShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.contourBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isEvent) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = eventSubtitle,
                            onValueChange = { if (it.length <= 36) eventSubtitle = it },
                            placeholder = { Text("Note", color = palette.textMuted) },
                            singleLine = true,
                            shape = AppShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.contourBorder,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (isEvent) {
                        DateButton("Target", targetDate.formatDisplay(), { pickingTarget = true }, Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EVENT_EMOJIS.forEach { emoji ->
                                val active = eventEmoji == emoji
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(AppShape)
                                        .background(if (active) palette.accentSoft else palette.surfaceMuted)
                                        .border(
                                            width = if (active) 1.dp else 0.dp,
                                            color = if (active) palette.accent else Color.Transparent,
                                            shape = AppShape
                                        )
                                        .squeezeClick(pressedScale = 0.88f) { eventEmoji = emoji }
                                ) {
                                    Text(if (emoji.isEmpty()) "—" else emoji, fontSize = 15.sp, color = palette.textSecondary)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateButton("Start", startDate.formatDisplay(), { pickingStart = true }, Modifier.weight(1f))
                            DateButton("Target", targetDate.formatDisplay(), { pickingTarget = true }, Modifier.weight(1f))
                        }
                    }
                }
            }

            // Event counter style
            if (isEvent) {
                item {
                    EditorCard(title = "Style") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EventCounterStyle.entries.forEach { style ->
                                CompactPill(style.shortLabel, eventCounterStyle == style, { eventCounterStyle = style })
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        EditorSwitchRow("Count up after", eventCountUpAfter) { eventCountUpAfter = it }
                    }
                }
            }

            // Background image (both Tasks & Events)
            item {
                EditorCard(title = "Image") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(AppShape)
                                .background(palette.accent)
                                .squeezeClick(pressedScale = 0.95f) {
                                    imagePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            Text(
                                text = if (eventImagePath == null) "Pick image" else "Change",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onAccent
                            )
                        }
                        if (eventImagePath != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(0.7f)
                                    .height(40.dp)
                                    .clip(AppShape)
                                    .background(palette.surfaceMuted)
                                    .squeezeClick(pressedScale = 0.95f) { eventImagePath = null }
                            ) {
                                Text("Remove", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.danger)
                            }
                        }
                    }

                    if (eventImagePath != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Overlay", fontSize = 13.sp, color = palette.textSecondary)
                            Text("${(eventImageScrim * 100f).roundToInt()}%", fontSize = 13.sp, color = palette.textPrimary)
                        }
                        SimpleSlider(
                            value = eventImageScrim,
                            onValueChange = { eventImageScrim = it },
                            valueRange = 0f..0.82f,
                            activeColor = palette.accent,
                            inactiveColor = palette.divider
                        )
                    }
                }
            }

            // Dots
            item {
                EditorCard(title = "Dots") {
                    if (isEvent) {
                        EditorSwitchRow("Show dots", eventShowDots) { eventShowDots = it }
                        if (eventShowDots) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(30, 60, 90, 180).forEach { days ->
                                    CompactPill("${days}d", eventDotWindowDays == days, { eventDotWindowDays = days }, Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    if (!isEvent || eventShowDots) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AccentColor.entries.forEach { option ->
                                val swatchColor = Color(option.colorFor(palette.isDark, customDotColorArgb))
                                val active = accentColor == option
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (active) palette.accentSoft else Color.Transparent)
                                        .border(if (active) 1.5.dp else 0.dp, if (active) palette.accent else Color.Transparent, CircleShape)
                                        .squeezeClick(pressedScale = 0.88f) { accentColor = option }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(1.dp, palette.contourBorder, CircleShape)
                                    )
                                }
                            }
                        }

                        if (accentColor == AccentColor.CUSTOM) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CustomColorPicker(
                                initialColorArgb = customDotColorArgb,
                                label = "Dot color",
                                onColorCommitted = { customDotColorArgb = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PassedDotMode.entries.forEach { mode ->
                                CompactPill(mode.label, passedDotMode == mode, { passedDotMode = mode }, Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GridDensityMode.entries.forEach { mode ->
                                CompactPill(mode.label, gridDensityMode == mode, { gridDensityMode = mode }, Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DotShape.entries.forEach { shape ->
                                CompactPill(shape.label, dotShape == shape, { dotShape = shape }, Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DotOrder.entries.forEach { order ->
                                CompactPill(order.label, dotOrder == order, { dotOrder = order }, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Card color (when no image)
            if (eventImagePath == null) {
                item {
                    EditorCard(title = "Card") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetBgPreset.entries.forEach { preset ->
                                val previewColor = Color(
                                    preset.resolveColor(
                                        isDark = palette.isDark,
                                        opacity = 1f,
                                        customRgb = customBgColorRgb,
                                        systemSeedArgb = null
                                    )
                                )
                                val active = bgPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(AppShape)
                                        .background(if (active) palette.accentSoft else Color.Transparent)
                                        .squeezeClick(pressedScale = 0.92f) { bgPreset = preset }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(previewColor)
                                            .border(1.dp, palette.contourBorder, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(preset.label, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1)
                                }
                            }
                        }
                        if (bgPreset == WidgetBgPreset.CUSTOM) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CustomColorPicker(
                                initialColorArgb = customBgColorRgb or (0xFF shl 24),
                                label = "Card color",
                                onColorCommitted = { customBgColorRgb = it and 0x00FFFFFF }
                            )
                        }
                    }
                }
            }

            // Display toggles
            item {
                EditorCard(title = "Display") {
                    if (!isEvent) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CounterFormat.entries.forEach { fmt ->
                                CompactPill(fmt.label, counterFormat == fmt, { counterFormat = fmt }, Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    EditorSwitchRow("Title", showTitle) { showTitle = it }
                    HorizontalDivider(color = palette.divider, thickness = 1.dp)
                    EditorSwitchRow("Target date", showTargetDate) { showTargetDate = it }
                    if (!isEvent || eventShowDots) {
                        HorizontalDivider(color = palette.divider, thickness = 1.dp)
                        EditorSwitchRow("Progress %", showProgress) { showProgress = it }
                        HorizontalDivider(color = palette.divider, thickness = 1.dp)
                        EditorSwitchRow("Today ring", highlightTodayDot) { highlightTodayDot = it }
                    }
                }
            }

            // Save button
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(AppShape)
                        .background(if (isValid) palette.accent else palette.surfaceMuted)
                        .squeezeClick(pressedScale = 0.96f, enabled = isValid) {
                            onSave(draftEvent.copy(title = title.trim()))
                        }
                ) {
                    Text(
                        text = if (editingEvent != null) "Save" else "Create",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isValid) palette.onAccent else palette.textMuted
                    )
                }
            }
        }
    }

    if (pickingStart) {
        LocalDateDialog(
            initialDate = startDate,
            onDismiss = { pickingStart = false },
            onSelected = {
                startDate = it
                if (targetDate.isBefore(it)) targetDate = it.plusDays(30)
                pickingStart = false
            }
        )
    }
    if (pickingTarget) {
        LocalDateDialog(
            initialDate = targetDate,
            onDismiss = { pickingTarget = false },
            onSelected = {
                targetDate = it
                pickingTarget = false
            }
        )
    }
}

@Composable
private fun EditorCard(
    title: String? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShape)
            .background(palette.surface)
            .border(1.dp, palette.contourBorder, AppShape)
            .padding(14.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        content()
    }
}

@Composable
private fun EditorSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squeezeClick(pressedScale = 0.98f) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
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
private fun DateButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(AppShape)
            .background(palette.surfaceMuted)
            .squeezeClick(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, fontSize = 11.sp, color = palette.textMuted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.textPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalDateDialog(
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSelected: (LocalDate) -> Unit
) {
    val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis ?: initialMillis
                onSelected(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = state)
    }
}
