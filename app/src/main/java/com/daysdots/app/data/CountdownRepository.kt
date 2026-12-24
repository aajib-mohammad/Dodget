package com.daysdots.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

private val Context.countdownStore: DataStore<Preferences> by preferencesDataStore(name = "days_dots_prefs")

class CountdownRepository(private val context: Context) {

    private object Keys {
        val EVENTS_JSON = stringPreferencesKey("events_json")
        val WIDGET_MAP_JSON = stringPreferencesKey("widget_map_json")
        val WIDGET_SNAPSHOTS_JSON = stringPreferencesKey("widget_snapshots_json")
        val PENDING_PIN_EVENT_ID = stringPreferencesKey("pending_pin_event_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NAV_BAR_SCALE = floatPreferencesKey("nav_bar_scale")
        val WIDGET_BG_OPACITY = floatPreferencesKey("widget_bg_opacity")
        val WIDGET_CORNER_RADIUS = intPreferencesKey("widget_corner_radius")
        val WIDGET_SHOW_BORDER = booleanPreferencesKey("widget_show_border")
        val WIDGET_DOT_GLOW = booleanPreferencesKey("widget_dot_glow")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val INITIALIZED = booleanPreferencesKey("initialized")
    }

    val stateFlow: Flow<AppState> = context.countdownStore.data.map { prefs ->
        if (prefs[Keys.INITIALIZED] != true) {
            seedState()
        } else {
            AppState(
                events = decodeEvents(prefs[Keys.EVENTS_JSON]),
                widgetAssignments = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]),
                widgetSnapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]),
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                navBarScale = (prefs[Keys.NAV_BAR_SCALE] ?: 1.0f).coerceIn(0.84f, 1.20f),
                widgetBgOpacity = (prefs[Keys.WIDGET_BG_OPACITY] ?: 0.86f).coerceIn(0.25f, 1.0f),
                widgetCornerRadiusDp = (prefs[Keys.WIDGET_CORNER_RADIUS] ?: 24).coerceIn(12, 32),
                widgetShowBorder = prefs[Keys.WIDGET_SHOW_BORDER] ?: true,
                widgetDotGlow = prefs[Keys.WIDGET_DOT_GLOW] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true
            )
        }
    }

    suspend fun getState(): AppState {
        ensureSeeded()
        return stateFlow.first()
    }

    suspend fun ensureSeeded() {
        context.countdownStore.edit { prefs ->
            if (prefs[Keys.INITIALIZED] != true) {
                val seed = seedState()
                prefs[Keys.EVENTS_JSON] = encodeEvents(seed.events)
                prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(seed.widgetAssignments)
                prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(seed.widgetSnapshots)
                prefs[Keys.THEME_MODE] = seed.themeMode.name
                prefs[Keys.NAV_BAR_SCALE] = seed.navBarScale
                prefs[Keys.WIDGET_BG_OPACITY] = seed.widgetBgOpacity
                prefs[Keys.WIDGET_CORNER_RADIUS] = seed.widgetCornerRadiusDp
                prefs[Keys.WIDGET_SHOW_BORDER] = seed.widgetShowBorder
                prefs[Keys.WIDGET_DOT_GLOW] = seed.widgetDotGlow
                prefs[Keys.HAPTICS_ENABLED] = seed.hapticsEnabled
                prefs[Keys.INITIALIZED] = true
            }
        }
    }

    /**
     * Inserts new items at the END (never shifting index 0) and returns (savedEvent, isEdit).
     * When editing an existing event, ONLY widgets assigned to that exact event ID get
     * their frozen snapshot refreshed — all other home screen widgets stay untouched.
     */
    suspend fun upsertEvent(event: CountdownEvent): Pair<CountdownEvent, Boolean> {
        ensureSeeded()
        var isEdit = false
        val normalized = if (event.id.isBlank()) {
            event.copy(id = UUID.randomUUID().toString().take(8))
        } else event

        context.countdownStore.edit { prefs ->
            val current = decodeEvents(prefs[Keys.EVENTS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == normalized.id }
            if (idx >= 0) {
                isEdit = true
                val oldImage = current[idx].eventImagePath
                current[idx] = normalized

                // Refresh ONLY snapshots for widgets bound to this exact edited event
                val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON])
                val snapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]).toMutableMap()
                var changedSnapshots = false
                map.forEach { (widgetId, boundEventId) ->
                    if (boundEventId == normalized.id) {
                        snapshots[widgetId] = normalized
                        changedSnapshots = true
                    }
                }
                if (changedSnapshots) {
                    prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)
                }

                // Only delete old image if no remaining event or widget snapshot references it
                if (oldImage != null && oldImage != normalized.eventImagePath) {
                    val stillUsed = current.any { it.eventImagePath == oldImage } ||
                        snapshots.values.any { it.eventImagePath == oldImage }
                    if (!stillUsed) EventImageStore.deleteImage(oldImage)
                }
            } else {
                // Append new item so existing order is never shifted
                current.add(normalized)
            }
            prefs[Keys.EVENTS_JSON] = encodeEvents(current)
        }
        return normalized to isEdit
    }

    suspend fun deleteEvent(eventId: String) {
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val current = decodeEvents(prefs[Keys.EVENTS_JSON])
            val deletedImage = current.firstOrNull { it.id == eventId }?.eventImagePath
            val remaining = current.filterNot { it.id == eventId }
            prefs[Keys.EVENTS_JSON] = encodeEvents(remaining)

            // Keep existing home screen widget snapshots intact (never overwrite another widget!)
            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            val snapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]).toMutableMap()
            map.entries.toList().forEach { (widgetId, boundId) ->
                if (boundId == eventId) {
                    // Ensure snapshot exists before removing live reference
                    if (!snapshots.containsKey(widgetId)) {
                        current.firstOrNull { it.id == eventId }?.let { snapshots[widgetId] = it }
                    }
                    map.remove(widgetId)
                }
            }
            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
            prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)

            if (deletedImage != null) {
                val stillUsed = remaining.any { it.eventImagePath == deletedImage } ||
                    snapshots.values.any { it.eventImagePath == deletedImage }
                if (!stillUsed) EventImageStore.deleteImage(deletedImage)
            }
        }
    }

    suspend fun setPendingPinEvent(eventId: String) {
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            prefs[Keys.PENDING_PIN_EVENT_ID] = eventId
        }
    }

    /**
     * Binds [appWidgetId] permanently to [eventId] and stores an independent frozen snapshot
     * of that event so creating or editing other items never mutates this widget.
     */
    suspend fun assignWidget(appWidgetId: Int, eventId: String) {
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val events = decodeEvents(prefs[Keys.EVENTS_JSON])
            val targetEvent = events.firstOrNull { it.id == eventId } ?: return@edit

            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            map[appWidgetId] = targetEvent.id
            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)

            val snapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]).toMutableMap()
            snapshots[appWidgetId] = targetEvent
            prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)

            if (prefs[Keys.PENDING_PIN_EVENT_ID] == eventId) {
                prefs.remove(Keys.PENDING_PIN_EVENT_ID)
            }
        }
    }

    /**
     * Resolves the EXACT event for a specific [appWidgetId].
     * If this is a newly placed widget without an assignment yet and a pending pin event
     * exists, atomically claims and freezes that event for this widget ID.
     * Never falls back to index 0 when another event is created later!
     */
    suspend fun resolveAndClaimEventForWidget(appWidgetId: Int): CountdownEvent? {
        ensureSeeded()
        var resolved: CountdownEvent? = null
        context.countdownStore.edit { prefs ->
            val events = decodeEvents(prefs[Keys.EVENTS_JSON])
            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            val snapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]).toMutableMap()

            // 1. Always prefer the widget's own independent frozen snapshot
            snapshots[appWidgetId]?.let { snap ->
                resolved = snap
                return@edit
            }

            // 2. Legacy assignment (upgrading from v4.0.x): freeze into snapshot right now
            val assignedId = map[appWidgetId]
            if (assignedId != null) {
                val found = events.firstOrNull { it.id == assignedId }
                if (found != null) {
                    snapshots[appWidgetId] = found
                    prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)
                    resolved = found
                    return@edit
                }
            }

            // 3. Brand new widget placed via requestPinAppWidget where launcher skipped config:
            //    claim the pending pinned event ID once and lock it forever.
            val pendingId = prefs[Keys.PENDING_PIN_EVENT_ID]
            if (!pendingId.isNullOrBlank()) {
                val pendingEvent = events.firstOrNull { it.id == pendingId }
                if (pendingEvent != null) {
                    map[appWidgetId] = pendingEvent.id
                    snapshots[appWidgetId] = pendingEvent
                    prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
                    prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)
                    prefs.remove(Keys.PENDING_PIN_EVENT_ID)
                    resolved = pendingEvent
                    return@edit
                }
            }

            // 4. Last resort only for completely unconfigured legacy widget:
            //    freeze the oldest existing item ONCE so later additions never hijack it.
            val firstExisting = events.firstOrNull()
            if (firstExisting != null) {
                map[appWidgetId] = firstExisting.id
                snapshots[appWidgetId] = firstExisting
                prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
                prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)
                resolved = firstExisting
            }
        }
        return resolved
    }

    suspend fun widgetIdsForEvent(eventId: String): List<Int> {
        val state = getState()
        return state.widgetAssignments.filterValues { it == eventId }.keys.toList()
    }

    suspend fun removeWidgets(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            val snapshots = decodeWidgetSnapshots(prefs[Keys.WIDGET_SNAPSHOTS_JSON]).toMutableMap()
            val removedImages = mutableListOf<String>()

            appWidgetIds.forEach { id ->
                map.remove(id)
                snapshots.remove(id)?.eventImagePath?.let { removedImages.add(it) }
            }

            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
            prefs[Keys.WIDGET_SNAPSHOTS_JSON] = encodeWidgetSnapshots(snapshots)

            val events = decodeEvents(prefs[Keys.EVENTS_JSON])
            removedImages.distinct().forEach { path ->
                val stillUsed = events.any { it.eventImagePath == path } ||
                    snapshots.values.any { it.eventImagePath == path }
                if (!stillUsed) EventImageStore.deleteImage(path)
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNavBarScale(scale: Float) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.NAV_BAR_SCALE] = scale.coerceIn(0.84f, 1.20f) }
    }

    suspend fun setWidgetBgOpacity(opacity: Float) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_BG_OPACITY] = opacity.coerceIn(0.25f, 1.0f) }
    }

    suspend fun setWidgetCornerRadius(dp: Int) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_CORNER_RADIUS] = dp.coerceIn(12, 32) }
    }

    suspend fun setWidgetShowBorder(show: Boolean) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_SHOW_BORDER] = show }
    }

    suspend fun setWidgetDotGlow(enabled: Boolean) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_DOT_GLOW] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    private fun encodeEventJson(event: CountdownEvent): JSONObject = JSONObject().apply {
        put("id", event.id)
        put("title", event.title)
        put("startDateIso", event.startDateIso)
        put("targetDateIso", event.targetDateIso)
        put("kind", event.kind.name)
        put("passedDotMode", event.passedDotMode.name)
        put("gridDensityMode", event.gridDensityMode.name)
        put("accentColor", event.accentColor.name)
        event.customDotColorArgb?.let { put("customDotColorArgb", it) }
        put("bgPreset", event.bgPreset.name)
        event.customBgColorRgb?.let { put("customBgColorRgb", it) }
        put("dotShape", event.dotShape.name)
        put("dotOrder", event.dotOrder.name)
        put("counterFormat", event.counterFormat.name)
        put("showTitle", event.showTitle)
        put("showTargetDate", event.showTargetDate)
        put("showProgress", event.showProgress)
        put("highlightTodayDot", event.highlightTodayDot)
        put("eventSubtitle", event.eventSubtitle)
        put("eventEmoji", event.eventEmoji)
        put("eventCounterStyle", event.eventCounterStyle.name)
        put("eventShowDots", event.eventShowDots)
        put("eventDotWindowDays", event.eventDotWindowDays)
        event.eventImagePath?.let { put("eventImagePath", it) }
        put("eventImageScrim", event.eventImageScrim.toDouble())
        put("eventCountUpAfter", event.eventCountUpAfter)
        put("createdAt", event.createdAt)
    }

    private fun decodeEventJson(obj: JSONObject): CountdownEvent = CountdownEvent(
        id = obj.getString("id"),
        title = obj.getString("title"),
        startDateIso = obj.optString("startDateIso", LocalDate.now().toString()),
        targetDateIso = obj.optString("targetDateIso", LocalDate.now().plusDays(30).toString()),
        kind = runCatching {
            ItemKind.valueOf(obj.optString("kind", ItemKind.DOT_WIDGET.name))
        }.getOrDefault(ItemKind.DOT_WIDGET),
        passedDotMode = runCatching {
            PassedDotMode.valueOf(obj.optString("passedDotMode", PassedDotMode.DIM.name))
        }.getOrDefault(PassedDotMode.DIM),
        gridDensityMode = runCatching {
            GridDensityMode.valueOf(obj.optString("gridDensityMode", GridDensityMode.EXACT.name))
        }.getOrDefault(GridDensityMode.EXACT),
        accentColor = runCatching {
            AccentColor.valueOf(obj.optString("accentColor", AccentColor.ORANGE.name))
        }.getOrDefault(AccentColor.ORANGE),
        customDotColorArgb = if (obj.has("customDotColorArgb")) obj.optInt("customDotColorArgb") else null,
        bgPreset = runCatching {
            WidgetBgPreset.valueOf(obj.optString("bgPreset", WidgetBgPreset.AUTO.name))
        }.getOrDefault(WidgetBgPreset.AUTO),
        customBgColorRgb = if (obj.has("customBgColorRgb")) obj.optInt("customBgColorRgb") else null,
        dotShape = runCatching {
            DotShape.valueOf(obj.optString("dotShape", DotShape.CIRCLE.name))
        }.getOrDefault(DotShape.CIRCLE),
        dotOrder = runCatching {
            DotOrder.valueOf(obj.optString("dotOrder", DotOrder.REMAINING_FIRST.name))
        }.getOrDefault(DotOrder.REMAINING_FIRST),
        counterFormat = runCatching {
            CounterFormat.valueOf(obj.optString("counterFormat", CounterFormat.DAYS_LEFT.name))
        }.getOrDefault(CounterFormat.DAYS_LEFT),
        showTitle = obj.optBoolean("showTitle", true),
        showTargetDate = obj.optBoolean("showTargetDate", true),
        showProgress = obj.optBoolean("showProgress", true),
        highlightTodayDot = obj.optBoolean("highlightTodayDot", true),
        eventSubtitle = obj.optString("eventSubtitle", ""),
        eventEmoji = obj.optString("eventEmoji", ""),
        eventCounterStyle = runCatching {
            EventCounterStyle.valueOf(obj.optString("eventCounterStyle", EventCounterStyle.BIG_DAYS.name))
        }.getOrDefault(EventCounterStyle.BIG_DAYS),
        eventShowDots = obj.optBoolean("eventShowDots", true),
        eventDotWindowDays = obj.optInt("eventDotWindowDays", 60),
        eventImagePath = obj.optString("eventImagePath").takeIf { it.isNotBlank() },
        eventImageScrim = obj.optDouble("eventImageScrim", 0.48).toFloat().coerceIn(0f, 0.85f),
        eventCountUpAfter = obj.optBoolean("eventCountUpAfter", true),
        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
    )

    private fun encodeEvents(events: List<CountdownEvent>): String {
        val array = JSONArray()
        events.forEach { array.put(encodeEventJson(it)) }
        return array.toString()
    }

    private fun decodeEvents(raw: String?): List<CountdownEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { decodeEventJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    private fun encodeWidgetMap(map: Map<Int, String>): String {
        val obj = JSONObject()
        map.forEach { (widgetId, eventId) -> obj.put(widgetId.toString(), eventId) }
        return obj.toString()
    }

    private fun decodeWidgetMap(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toIntOrNull() ?: continue
                result[id] = obj.getString(key)
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeWidgetSnapshots(map: Map<Int, CountdownEvent>): String {
        val obj = JSONObject()
        map.forEach { (widgetId, event) -> obj.put(widgetId.toString(), encodeEventJson(event)) }
        return obj.toString()
    }

    private fun decodeWidgetSnapshots(raw: String?): Map<Int, CountdownEvent> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, CountdownEvent>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val id = key.toIntOrNull() ?: continue
                result[id] = decodeEventJson(obj.getJSONObject(key))
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun seedState(): AppState {
        val today = LocalDate.now()
        val seededEvents = listOf(
            CountdownEvent(
                id = "evt_exam",
                title = "Exam Day",
                startDateIso = today.minusDays(18).toString(),
                targetDateIso = today.plusDays(42).toString(),
                kind = ItemKind.DOT_WIDGET,
                passedDotMode = PassedDotMode.DIM,
                gridDensityMode = GridDensityMode.EXACT,
                accentColor = AccentColor.ORANGE,
                bgPreset = WidgetBgPreset.AUTO,
                dotShape = DotShape.CIRCLE
            ),
            CountdownEvent(
                id = "evt_trip",
                title = "Tokyo Trip",
                startDateIso = today.minusDays(12).toString(),
                targetDateIso = today.plusDays(24).toString(),
                kind = ItemKind.DOT_WIDGET,
                passedDotMode = PassedDotMode.REMOVE,
                gridDensityMode = GridDensityMode.EXACT,
                accentColor = AccentColor.CYAN,
                bgPreset = WidgetBgPreset.SLATE,
                dotShape = DotShape.SQUIRCLE
            ),
            CountdownEvent(
                id = "ev_vacation",
                title = "Goa Trip",
                startDateIso = today.toString(),
                targetDateIso = today.plusDays(60).toString(),
                kind = ItemKind.EVENT_COUNTER,
                eventSubtitle = "Flights booked",
                eventEmoji = "✈️",
                eventCounterStyle = EventCounterStyle.BIG_DAYS,
                eventShowDots = true,
                eventDotWindowDays = 60,
                accentColor = AccentColor.AMBER,
                bgPreset = WidgetBgPreset.SLATE,
                dotShape = DotShape.CIRCLE
            ),
            CountdownEvent(
                id = "ev_birthday",
                title = "Birthday",
                startDateIso = today.toString(),
                targetDateIso = today.plusDays(115).toString(),
                kind = ItemKind.EVENT_COUNTER,
                eventSubtitle = "",
                eventEmoji = "🎂",
                eventCounterStyle = EventCounterStyle.YMD_BREAKDOWN,
                eventShowDots = true,
                eventDotWindowDays = 90,
                accentColor = AccentColor.ROSE,
                bgPreset = WidgetBgPreset.PLUM,
                dotShape = DotShape.SQUIRCLE
            )
        )
        return AppState(
            events = seededEvents,
            widgetAssignments = emptyMap(),
            widgetSnapshots = emptyMap(),
            themeMode = ThemeMode.SYSTEM,
            navBarScale = 1.0f,
            widgetBgOpacity = 0.86f,
            widgetCornerRadiusDp = 24,
            widgetShowBorder = true,
            widgetDotGlow = false,
            hapticsEnabled = true
        )
    }
}
