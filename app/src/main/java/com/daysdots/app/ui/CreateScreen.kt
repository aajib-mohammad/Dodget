package com.daysdots.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import com.daysdots.app.ui.components.SimpleSlider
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
import com.daysdots.app.ui.theme.LocalGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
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

    var kind by remember(editingEvent, initialKind) {
        mutableStateOf(editingEvent?.kind ?: initialKind)
    }
    var title by remember(editingEvent) { mutableStateOf(editingEvent?.title ?: "") }
    var startDate by remember(editingEvent) { mutableStateOf(editingEvent?.startDate ?: LocalDate.now()) }
    var targetDate by remember(editingEvent) {
        mutableStateOf(editingEvent?.targetDate ?: LocalDate.now().plusDays(60))
    }
    var passedDotMode by remember(editingEvent) {
        mutableStateOf(editingEvent?.passedDotMode ?: PassedDotMode.DIM)
    }
    var gridDensityMode by remember(editingEvent) {
        mutableStateOf(editingEvent?.gridDensityMode ?: GridDensityMode.EXACT)
    }
    var accentColor by remember(editingEvent) {
        mutableStateOf(editingEvent?.accentColor ?: AccentColor.ORANGE)
    }
    var customDotColorArgb by remember(editingEvent) {
        mutableIntStateOf(editingEvent?.customDotColorArgb ?: 0xFFFF8A3D.toInt())
    }
    var bgPreset by remember(editingEvent) {
        mutableStateOf(editingEvent?.bgPreset ?: WidgetBgPreset.AUTO)
    }
    var customBgColorRgb by remember(editingEvent) {
        mutableIntStateOf(editingEvent?.customBgColorRgb ?: 0x1E2638)
    }
    var dotShape by remember(editingEvent) {
        mutableStateOf(editingEvent?.dotShape ?: DotShape.CIRCLE)
    }
    var dotOrder by remember(editingEvent) {
        mutableStateOf(editingEvent?.dotOrder ?: DotOrder.REMAINING_FIRST)
    }
    var counterFormat by remember(editingEvent) {
        mutableStateOf(editingEvent?.counterFormat ?: CounterFormat.DAYS_LEFT)
    }
    var showTitle by remember(editingEvent) { mutableStateOf(editingEvent?.showTitle ?: true) }
    var showTargetDate by remember(editingEvent) { mutableStateOf(editingEvent?.showTargetDate ?: true) }
    var showProgress by remember(editingEvent) { mutableStateOf(editingEvent?.showProgress ?: true) }
    var highlightTodayDot by remember(editingEvent) { mutableStateOf(editingEvent?.highlightTodayDot ?: true) }

    // Event Counter (target-date-only) state
    var eventSubtitle by remember(editingEvent) { mutableStateOf(editingEvent?.eventSubtitle ?: "") }
    var eventEmoji by remember(editingEvent) { mutableStateOf(editingEvent?.eventEmoji ?: "") }
    var eventCounterStyle by remember(editingEvent) {
        mutableStateOf(editingEvent?.eventCounterStyle ?: EventCounterStyle.BIG_DAYS)
    }
    var eventShowDots by remember(editingEvent) { mutableStateOf(editingEvent?.eventShowDots ?: true) }
    var eventDotWindowDays by remember(editingEvent) {
        mutableIntStateOf(editingEvent?.eventDotWindowDays ?: 60)
    }
    var eventImagePath by remember(editingEvent) { mutableStateOf(editingEvent?.eventImagePath) }
    var eventImageScrim by remember(editingEvent) {
        mutableFloatStateOf(editingEvent?.eventImageScrim ?: 0.48f)
    }
    var eventCountUpAfter by remember(editingEvent) {
        mutableStateOf(editingEvent?.eventCountUpAfter ?: true)
    }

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
                    android.widget.Toast.makeText(
                        context,
                        "Image applied — tap Save to update widgets",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        "Couldn't load that image — try another photo",
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val isEvent = kind == ItemKind.EVENT_COUNTER
    val draftEvent = CountdownEvent(
        id = editingEvent?.id ?: "",
        title = title.ifBlank { if (isEvent) "Vacation" else "My Goal" },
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
    val totalDays = ChronoUnit.DAYS.between(startDate, targetDate).toInt().coerceAtLeast(0)
    val isValid = title.isNotBlank() && (isEvent || !targetDate.isBefore(startDate))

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
            // Header + 2-segment toggle: Dot Widgets | Events
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (editingEvent == null) "Create" else "Edit",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (isEvent) {
                                    "Target-date days counter · photo & dot options"
                                } else {
                                    "$totalDays total days · ${draftSnapshot.totalDots} dots"
                                },
                                fontSize = 12.sp,
                                color = palette.textMuted
                            )
                        }
                        if (editingEvent != null) {
                            TextButton(onClick = onCancel) {
                                Text("Cancel", color = palette.textSecondary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    KindSegmentedToggle(
                        selected = kind,
                        onSelect = { kind = it }
                    )
                }
            }

            // Live Preview
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.outline, RoundedCornerShape(24.dp))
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
                            SmallPill(
                                label = sz.label,
                                selected = previewSize == sz,
                                onClick = { previewSize = sz }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    DotGridPreviewCard(
                        snapshot = draftSnapshot,
                        size = previewSize,
                        appState = appState
                    )
                }
            }

            // Details
            item {
                GlassSectionCard(title = if (isEvent) "Event Details" else "Task Details") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 28) title = it },
                        label = { Text(if (isEvent) "Event name" else "Task title") },
                        placeholder = { Text(if (isEvent) "Goa Vacation, Birthday..." else "Exam Day, Trip...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary,
                            focusedLabelColor = palette.accent,
                            unfocusedLabelColor = palette.textMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (isEvent) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = eventSubtitle,
                            onValueChange = { if (it.length <= 36) eventSubtitle = it },
                            label = { Text("Note / subtitle (optional)") },
                            placeholder = { Text("Packing, flights & hotel...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.outline,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isEvent) {
                        DateBox(
                            label = "Target event date",
                            value = targetDate.formatDisplay(),
                            onClick = { pickingTarget = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FieldCaption("Badge emoji")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EVENT_EMOJIS.forEach { emoji ->
                                val selected = eventEmoji == emoji
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) palette.accentContainer else palette.surfaceContainer)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) palette.accent else palette.outline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { eventEmoji = emoji }
                                ) {
                                    Text(
                                        text = if (emoji.isEmpty()) "—" else emoji,
                                        fontSize = 16.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DateBox(
                                label = "Start date",
                                value = startDate.formatDisplay(),
                                onClick = { pickingStart = true },
                                modifier = Modifier.weight(1f)
                            )
                            DateBox(
                                label = "Target date",
                                value = targetDate.formatDisplay(),
                                onClick = { pickingTarget = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (targetDate.isBefore(startDate)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Target date must be on or after start date.",
                                fontSize = 12.sp,
                                color = palette.danger
                            )
                        }
                    }
                }
            }

            // Event-specific Counter Style + Photo Picker
            if (isEvent) {
                item {
                    GlassSectionCard(title = "Days Counter Style") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EventCounterStyle.entries.forEach { style ->
                                SmallPill(
                                    label = style.label,
                                    selected = eventCounterStyle == style,
                                    onClick = { eventCounterStyle = style }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ToggleRow(
                            label = "Count up after event passes",
                            subtitle = "Shows \"5 DAYS SINCE\" once the date is in the past",
                            checked = eventCountUpAfter
                        ) { eventCountUpAfter = it }
                    }
                }
            }

            // Image Background (available for both Tasks and Events)
            item {
                GlassSectionCard(title = "Background Image") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (eventImagePath == null) "Pick Image" else "Change Image",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (eventImagePath != null) {
                            OutlinedButton(
                                onClick = { eventImagePath = null },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(0.8f)
                            ) {
                                Text("Remove", color = palette.danger, fontSize = 13.sp)
                            }
                        }
                    }

                    if (eventImagePath != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Image dark overlay", fontSize = 13.sp, color = palette.textSecondary)
                            Text(
                                "${(eventImageScrim * 100f).roundToInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                        SimpleSlider(
                            value = eventImageScrim,
                            onValueChange = { eventImageScrim = it },
                            valueRange = 0f..0.82f,
                            activeColor = palette.accent,
                            inactiveColor = palette.outline
                        )
                    }
                }
            }

            // Dot Settings (always for Tasks, toggleable for Events)
            item {
                GlassSectionCard(title = if (isEvent) "Event Dots (Optional)" else "Dot Style & Grid") {
                    if (isEvent) {
                        ToggleRow(
                            label = "Show dots on event widget",
                            checked = eventShowDots
                        ) { eventShowDots = it }
                        if (eventShowDots) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FieldCaption("Dot span before event")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(30, 60, 90, 180).forEach { days ->
                                    ChoicePill(
                                        label = "${days}d",
                                        selected = eventDotWindowDays == days,
                                        onClick = { eventDotWindowDays = days },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    if (!isEvent || eventShowDots) {
                        FieldCaption("Dot color")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentColor.entries.forEach { option ->
                                val swatchColor = Color(option.colorFor(palette.isDark, customDotColorArgb))
                                val selected = accentColor == option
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
                                        .clickable { accentColor = option }
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .border(1.dp, palette.outline, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = option.label,
                                        fontSize = 11.sp,
                                        color = if (selected) palette.textPrimary else palette.textMuted
                                    )
                                }
                            }
                        }

                        if (accentColor == AccentColor.CUSTOM) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CustomColorPicker(
                                initialColorArgb = customDotColorArgb,
                                label = "Custom Dot Color",
                                onColorCommitted = { customDotColorArgb = it }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FieldCaption("Passed dot behavior")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PassedDotMode.entries.forEach { mode ->
                                ChoicePill(
                                    label = mode.label,
                                    selected = passedDotMode == mode,
                                    onClick = { passedDotMode = mode },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FieldCaption("Scaling (>100 days)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GridDensityMode.entries.forEach { mode ->
                                ChoicePill(
                                    label = mode.label,
                                    selected = gridDensityMode == mode,
                                    onClick = { gridDensityMode = mode },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FieldCaption("Dot shape")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DotShape.entries.forEach { shape ->
                                ChoicePill(
                                    label = shape.label,
                                    selected = dotShape == shape,
                                    onClick = { dotShape = shape },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FieldCaption("Dot order")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DotOrder.entries.forEach { order ->
                                ChoicePill(
                                    label = order.label,
                                    selected = dotOrder == order,
                                    onClick = { dotOrder = order },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Flat Background Preset (when no custom photo is selected)
            if (eventImagePath == null) {
                item {
                    GlassSectionCard(title = "Card Color") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WidgetBgPreset.entries.forEach { preset ->
                                val previewColor = Color(
                                    preset.resolveColor(
                                        isDark = palette.isDark,
                                        opacity = 1f,
                                        customRgb = customBgColorRgb,
                                        systemSeedArgb = if (appState.useSystemColors) palette.accentArgb else null
                                    )
                                )
                                val selected = bgPreset == preset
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
                                        .clickable { bgPreset = preset }
                                        .padding(horizontal = 9.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(previewColor)
                                            .border(1.dp, palette.outline, RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.label,
                                        fontSize = 11.sp,
                                        color = if (selected) palette.textPrimary else palette.textMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (bgPreset == WidgetBgPreset.CUSTOM) {
                            Spacer(modifier = Modifier.height(10.dp))
                            CustomColorPicker(
                                initialColorArgb = customBgColorRgb or (0xFF shl 24),
                                label = "Custom Card Color",
                                onColorCommitted = { customBgColorRgb = it and 0x00FFFFFF }
                            )
                        }
                    }
                }
            }

            // Labels & Display
            item {
                GlassSectionCard(title = "Display Options") {
                    if (!isEvent) {
                        FieldCaption("Counter style")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CounterFormat.entries.forEach { fmt ->
                                ChoicePill(
                                    label = fmt.label,
                                    selected = counterFormat == fmt,
                                    onClick = { counterFormat = fmt },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    ToggleRow("Show title", showTitle) { showTitle = it }
                    ToggleRow("Show target date", showTargetDate) { showTargetDate = it }
                    if (!isEvent || eventShowDots) {
                        ToggleRow("Show progress %", showProgress) { showProgress = it }
                        ToggleRow("Highlight today's dot", highlightTodayDot) { highlightTodayDot = it }
                    }
                }
            }

            // Save Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (editingEvent != null) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text("Cancel", color = palette.textPrimary)
                        }
                    }
                    Button(
                        onClick = { onSave(draftEvent.copy(title = title.trim())) },
                        enabled = isValid,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(52.dp)
                    ) {
                        Text(
                            text = when {
                                editingEvent != null -> "Save Changes"
                                isEvent -> "Create Event"
                                else -> "Create Task"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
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
internal fun KindSegmentedToggle(
    selected: ItemKind,
    onSelect: (ItemKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceContainer)
            .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ItemKind.entries.forEach { item ->
            val active = selected == item
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) palette.accent else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = item.label,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) palette.onAccent else palette.textSecondary
                )
            }
        }
    }
}

@Composable
internal fun GlassSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.9.sp,
            color = palette.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
internal fun FieldCaption(text: String) {
    val palette = LocalGlassPalette.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = palette.textSecondary,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
internal fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent else palette.surfaceContainer)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) palette.onAccent else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
internal fun SmallPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.accent else palette.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) palette.onAccent else palette.textSecondary
        )
    }
}

@Composable
internal fun ToggleRow(
    label: String,
    checked: Boolean,
    subtitle: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = palette.textMuted,
                    lineHeight = 14.sp
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.surfaceContainerHigh
            )
        )
    }
}

@Composable
private fun DateBox(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surfaceContainer)
            .border(1.dp, palette.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = palette.textMuted)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary
        )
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
            }) { Text("Select") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = state)
    }
}
