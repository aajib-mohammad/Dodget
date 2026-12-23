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
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_SYSTEM_COLORS = booleanPreferencesKey("use_system_colors")
        val CUSTOM_APP_ACCENT = intPreferencesKey("custom_app_accent")
        val NAV_BAR_SCALE = floatPreferencesKey("nav_bar_scale")
        val WIDGET_BG_OPACITY = floatPreferencesKey("widget_bg_opacity")
        val WIDGET_CORNER_RADIUS = intPreferencesKey("widget_corner_radius")
        val WIDGET_SHOW_BORDER = booleanPreferencesKey("widget_show_border")
        val WIDGET_DOT_GLOW = booleanPreferencesKey("widget_dot_glow")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BATTERY_BANNER_DISMISSED = booleanPreferencesKey("battery_banner_dismissed")
        val INITIALIZED = booleanPreferencesKey("initialized")
    }

    val stateFlow: Flow<AppState> = context.countdownStore.data.map { prefs ->
        if (prefs[Keys.INITIALIZED] != true) {
            seedState()
        } else {
            AppState(
                events = decodeEvents(prefs[Keys.EVENTS_JSON]),
                widgetAssignments = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]),
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                useSystemColors = prefs[Keys.USE_SYSTEM_COLORS] ?: true,
                customAppAccentArgb = prefs[Keys.CUSTOM_APP_ACCENT] ?: 0xFFFF8A3D.toInt(),
                navBarScale = (prefs[Keys.NAV_BAR_SCALE] ?: 1.0f).coerceIn(0.82f, 1.28f),
                widgetBgOpacity = (prefs[Keys.WIDGET_BG_OPACITY] ?: 0.88f).coerceIn(0.20f, 1.0f),
                widgetCornerRadiusDp = (prefs[Keys.WIDGET_CORNER_RADIUS] ?: 24).coerceIn(12, 34),
                widgetShowBorder = prefs[Keys.WIDGET_SHOW_BORDER] ?: true,
                widgetDotGlow = prefs[Keys.WIDGET_DOT_GLOW] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                batteryBannerDismissed = prefs[Keys.BATTERY_BANNER_DISMISSED] ?: false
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
                prefs[Keys.THEME_MODE] = seed.themeMode.name
                prefs[Keys.USE_SYSTEM_COLORS] = seed.useSystemColors
                prefs[Keys.CUSTOM_APP_ACCENT] = seed.customAppAccentArgb
                prefs[Keys.NAV_BAR_SCALE] = seed.navBarScale
                prefs[Keys.WIDGET_BG_OPACITY] = seed.widgetBgOpacity
                prefs[Keys.WIDGET_CORNER_RADIUS] = seed.widgetCornerRadiusDp
                prefs[Keys.WIDGET_SHOW_BORDER] = seed.widgetShowBorder
                prefs[Keys.WIDGET_DOT_GLOW] = seed.widgetDotGlow
                prefs[Keys.HAPTICS_ENABLED] = seed.hapticsEnabled
                prefs[Keys.BATTERY_BANNER_DISMISSED] = false
                prefs[Keys.INITIALIZED] = true
            }
        }
    }

    suspend fun upsertEvent(event: CountdownEvent): CountdownEvent {
        ensureSeeded()
        val normalized = if (event.id.isBlank()) {
            event.copy(id = UUID.randomUUID().toString().take(8))
        } else event

        context.countdownStore.edit { prefs ->
            val current = decodeEvents(prefs[Keys.EVENTS_JSON]).toMutableList()
            val idx = current.indexOfFirst { it.id == normalized.id }
            if (idx >= 0) {
                val oldImage = current[idx].eventImagePath
                if (oldImage != null && oldImage != normalized.eventImagePath) {
                    EventImageStore.deleteImage(oldImage)
                }
                current[idx] = normalized
            } else {
                current.add(0, normalized)
            }
            prefs[Keys.EVENTS_JSON] = encodeEvents(current)
        }
        return normalized
    }

    suspend fun deleteEvent(eventId: String) {
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val current = decodeEvents(prefs[Keys.EVENTS_JSON])
            current.firstOrNull { it.id == eventId }?.eventImagePath?.let {
                EventImageStore.deleteImage(it)
            }
            val remaining = current.filterNot { it.id == eventId }
            prefs[Keys.EVENTS_JSON] = encodeEvents(remaining)

            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            val fallbackId = remaining.firstOrNull()?.id
            map.keys.toList().forEach { widgetId ->
                if (map[widgetId] == eventId) {
                    if (fallbackId != null) map[widgetId] = fallbackId else map.remove(widgetId)
                }
            }
            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
        }
    }

    suspend fun assignWidget(appWidgetId: Int, eventId: String) {
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            map[appWidgetId] = eventId
            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
        }
    }

    suspend fun removeWidgets(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        ensureSeeded()
        context.countdownStore.edit { prefs ->
            val map = decodeWidgetMap(prefs[Keys.WIDGET_MAP_JSON]).toMutableMap()
            appWidgetIds.forEach { map.remove(it) }
            prefs[Keys.WIDGET_MAP_JSON] = encodeWidgetMap(map)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseSystemColors(enabled: Boolean) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.USE_SYSTEM_COLORS] = enabled }
    }

    suspend fun setCustomAppAccent(argb: Int) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.CUSTOM_APP_ACCENT] = argb }
    }

    suspend fun setNavBarScale(scale: Float) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.NAV_BAR_SCALE] = scale.coerceIn(0.82f, 1.28f) }
    }

    suspend fun setWidgetBgOpacity(opacity: Float) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_BG_OPACITY] = opacity.coerceIn(0.20f, 1.0f) }
    }

    suspend fun setWidgetCornerRadius(dp: Int) {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.WIDGET_CORNER_RADIUS] = dp.coerceIn(12, 34) }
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

    suspend fun dismissBatteryBanner() {
        ensureSeeded()
        context.countdownStore.edit { it[Keys.BATTERY_BANNER_DISMISSED] = true }
    }

    fun resolveEventForWidget(state: AppState, appWidgetId: Int): CountdownEvent? {
        val assignedId = state.widgetAssignments[appWidgetId]
        return state.events.firstOrNull { it.id == assignedId }
            ?: state.events.firstOrNull()
    }

    private fun encodeEvents(events: List<CountdownEvent>): String {
        val array = JSONArray()
        events.forEach { event ->
            array.put(
                JSONObject().apply {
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
            )
        }
        return array.toString()
    }

    private fun decodeEvents(raw: String?): List<CountdownEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                CountdownEvent(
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
                        EventCounterStyle.valueOf(
                            obj.optString("eventCounterStyle", EventCounterStyle.BIG_DAYS.name)
                        )
                    }.getOrDefault(EventCounterStyle.BIG_DAYS),
                    eventShowDots = obj.optBoolean("eventShowDots", true),
                    eventDotWindowDays = obj.optInt("eventDotWindowDays", 60),
                    eventImagePath = obj.optString("eventImagePath").takeIf { it.isNotBlank() },
                    eventImageScrim = obj.optDouble("eventImageScrim", 0.48).toFloat().coerceIn(0f, 0.85f),
                    eventCountUpAfter = obj.optBoolean("eventCountUpAfter", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWidgetMap(map: Map<Int, String>): String {
        val obj = JSONObject()
        map.forEach { (widgetId, eventId) ->
            obj.put(widgetId.toString(), eventId)
        }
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
                id = "evt_year",
                title = "Year End",
                startDateIso = today.minusDays(200).toString(),
                targetDateIso = today.plusDays(165).toString(),
                kind = ItemKind.DOT_WIDGET,
                passedDotMode = PassedDotMode.DIM,
                gridDensityMode = GridDensityMode.COMPACT,
                accentColor = AccentColor.MINT,
                bgPreset = WidgetBgPreset.FOREST,
                dotShape = DotShape.CIRCLE
            ),
            CountdownEvent(
                id = "ev_vacation",
                title = "Goa Vacation",
                startDateIso = today.toString(),
                targetDateIso = today.plusDays(60).toString(),
                kind = ItemKind.EVENT_COUNTER,
                eventSubtitle = "Flights & beach trip",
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
                eventSubtitle = "Celebration day",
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
            themeMode = ThemeMode.SYSTEM,
            useSystemColors = true,
            customAppAccentArgb = 0xFFFF8A3D.toInt(),
            navBarScale = 1.0f,
            widgetBgOpacity = 0.88f,
            widgetCornerRadiusDp = 24,
            widgetShowBorder = true,
            widgetDotGlow = false,
            hapticsEnabled = true,
            batteryBannerDismissed = false
        )
    }
}
