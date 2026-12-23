package com.daysdots.app

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.daysdots.app.alarm.MidnightScheduler
import com.daysdots.app.data.AppState
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.PreviewWidgetSize
import com.daysdots.app.ui.MainScreen
import com.daysdots.app.ui.theme.DaysDotsTheme
import com.daysdots.app.widget.DaysDotsWidget10x2Provider
import com.daysdots.app.widget.DaysDotsWidget10x4Provider
import com.daysdots.app.widget.DaysDotsWidget10x6Provider
import com.daysdots.app.widget.DaysDotsWidget12x4Provider
import com.daysdots.app.widget.DaysDotsWidget2x2Provider
import com.daysdots.app.widget.DaysDotsWidget2x4Provider
import com.daysdots.app.widget.DaysDotsWidget4x2Provider
import com.daysdots.app.widget.DaysDotsWidget4x4Provider
import com.daysdots.app.widget.DaysDotsWidget6x2Provider
import com.daysdots.app.widget.DaysDotsWidget6x4Provider
import com.daysdots.app.widget.DaysDotsWidget8x2Provider
import com.daysdots.app.widget.DaysDotsWidget8x4Provider
import com.daysdots.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_ITEM_KIND = "extra_item_kind"
    }

    private var selectedEventId by mutableStateOf<String?>(null)
    private var initialHomeKind by mutableStateOf(ItemKind.DOT_WIDGET)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        selectedEventId = intent.getStringExtra(EXTRA_EVENT_ID)
        intent.getStringExtra(EXTRA_ITEM_KIND)?.let { raw ->
            runCatching { ItemKind.valueOf(raw) }.getOrNull()?.let { initialHomeKind = it }
        }

        val repo = (application as DaysDotsApp).repository
        lifecycleScope.launch {
            repo.ensureSeeded()
            MidnightScheduler.scheduleNextMidnight(this@MainActivity)
        }

        setContent {
            val state by repo.stateFlow.collectAsState(initial = AppState())

            DaysDotsTheme(
                themeMode = state.themeMode,
                useSystemColors = state.useSystemColors,
                customAppAccentArgb = state.customAppAccentArgb
            ) {
                MainScreen(
                    state = state,
                    selectedEventId = selectedEventId,
                    initialHomeKind = initialHomeKind,
                    onSelectEvent = { selectedEventId = it },
                    onSaveEvent = { event ->
                        lifecycleScope.launch {
                            val saved = repo.upsertEvent(event)
                            selectedEventId = saved.id
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                            MidnightScheduler.scheduleNextMidnight(this@MainActivity)
                        }
                    },
                    onDeleteEvent = { id ->
                        lifecycleScope.launch {
                            repo.deleteEvent(id)
                            if (selectedEventId == id) selectedEventId = null
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetThemeMode = { mode ->
                        lifecycleScope.launch {
                            repo.setThemeMode(mode)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetUseSystemColors = { enabled ->
                        lifecycleScope.launch {
                            repo.setUseSystemColors(enabled)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetCustomAppAccent = { argb ->
                        lifecycleScope.launch { repo.setCustomAppAccent(argb) }
                    },
                    onCommitNavBarScale = { scale ->
                        lifecycleScope.launch { repo.setNavBarScale(scale) }
                    },
                    onCommitWidgetBgOpacity = { opacity ->
                        lifecycleScope.launch {
                            repo.setWidgetBgOpacity(opacity)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onCommitWidgetCornerRadius = { radiusDp ->
                        lifecycleScope.launch {
                            repo.setWidgetCornerRadius(radiusDp)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetWidgetShowBorder = { show ->
                        lifecycleScope.launch {
                            repo.setWidgetShowBorder(show)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetWidgetDotGlow = { enabled ->
                        lifecycleScope.launch {
                            repo.setWidgetDotGlow(enabled)
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                        }
                    },
                    onSetHapticsEnabled = { enabled ->
                        lifecycleScope.launch { repo.setHapticsEnabled(enabled) }
                    },
                    onPinWidget = { size -> requestPinWidget(size) },
                    onRefreshWidgetsNow = {
                        lifecycleScope.launch {
                            WidgetUpdater.updateAllWidgets(this@MainActivity)
                            MidnightScheduler.scheduleNextMidnight(this@MainActivity)
                            Toast.makeText(
                                this@MainActivity,
                                "Widgets refreshed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_EVENT_ID)?.let { selectedEventId = it }
        intent.getStringExtra(EXTRA_ITEM_KIND)?.let { raw ->
            runCatching { ItemKind.valueOf(raw) }.getOrNull()?.let { initialHomeKind = it }
        }
    }

    private fun requestPinWidget(size: PreviewWidgetSize) {
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            Toast.makeText(
                this,
                "Long-press your home screen to add a Dodget widget.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val providerClass = when (size) {
            PreviewWidgetSize.SMALL_2X2 -> DaysDotsWidget2x2Provider::class.java
            PreviewWidgetSize.TALL_2X4 -> DaysDotsWidget2x4Provider::class.java
            PreviewWidgetSize.WIDE_4X2 -> DaysDotsWidget4x2Provider::class.java
            PreviewWidgetSize.LARGE_4X4 -> DaysDotsWidget4x4Provider::class.java
            PreviewWidgetSize.PANO_6X2 -> DaysDotsWidget6x2Provider::class.java
            PreviewWidgetSize.SHOWCASE_6X4 -> DaysDotsWidget6x4Provider::class.java
            PreviewWidgetSize.ULTRA_8X2 -> DaysDotsWidget8x2Provider::class.java
            PreviewWidgetSize.BOARD_8X4 -> DaysDotsWidget8x4Provider::class.java
            PreviewWidgetSize.CINEMA_10X2 -> DaysDotsWidget10x2Provider::class.java
            PreviewWidgetSize.STUDIO_10X4 -> DaysDotsWidget10x4Provider::class.java
            PreviewWidgetSize.CANVAS_10X6 -> DaysDotsWidget10x6Provider::class.java
            PreviewWidgetSize.MEGA_12X4 -> DaysDotsWidget12x4Provider::class.java
        }
        val component = ComponentName(this, providerClass)
        val requested = manager.requestPinAppWidget(component, null, null)
        if (!requested) {
            Toast.makeText(
                this,
                "Long-press your home screen to place the widget.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
