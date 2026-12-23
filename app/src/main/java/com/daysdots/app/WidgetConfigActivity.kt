package com.daysdots.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.daysdots.app.alarm.MidnightScheduler
import com.daysdots.app.data.AppState
import com.daysdots.app.data.CountdownEvent
import com.daysdots.app.data.EventImageStore
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.formatDisplay
import com.daysdots.app.ui.CreateScreen
import com.daysdots.app.ui.SmallPill
import com.daysdots.app.ui.components.DotGridCanvas
import com.daysdots.app.ui.theme.DaysDotsTheme
import com.daysdots.app.ui.theme.LocalGlassPalette
import com.daysdots.app.widget.WidgetUpdater
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val repo = (application as DaysDotsApp).repository
        lifecycleScope.launch { repo.ensureSeeded() }

        setContent {
            val state by repo.stateFlow.collectAsState(initial = AppState())
            var showCreator by remember { mutableStateOf(false) }
            var filterKind by remember { mutableStateOf<ItemKind?>(null) }

            DaysDotsTheme(
                themeMode = state.themeMode,
                useSystemColors = state.useSystemColors,
                customAppAccentArgb = state.customAppAccentArgb
            ) {
                val palette = LocalGlassPalette.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (showCreator) {
                        CreateScreen(
                            appState = state,
                            initialKind = filterKind ?: ItemKind.DOT_WIDGET,
                            editingEvent = null,
                            bottomInsetPaddingDp = 32,
                            onCancel = { showCreator = false },
                            onSave = { draft ->
                                showCreator = false
                                lifecycleScope.launch {
                                    val created = repo.upsertEvent(draft)
                                    selectEventAndFinish(created)
                                }
                            }
                        )
                    } else {
                        val visibleItems = remember(state.events, filterKind) {
                            if (filterKind == null) state.events else state.events.filter { it.kind == filterKind }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Pick Widget Content",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "Choose any Task or Event",
                                        fontSize = 12.sp,
                                        color = palette.textMuted
                                    )
                                }
                                TextButton(onClick = { finish() }) {
                                    Text("Cancel", color = palette.textSecondary)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SmallPill("All", filterKind == null) { filterKind = null }
                                SmallPill("Tasks", filterKind == ItemKind.DOT_WIDGET) {
                                    filterKind = ItemKind.DOT_WIDGET
                                }
                                SmallPill("Events", filterKind == ItemKind.EVENT_COUNTER) {
                                    filterKind = ItemKind.EVENT_COUNTER
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(visibleItems, key = { it.id }) { event ->
                                    val snapshot = remember(event) { event.snapshot() }
                                    val isEvent = event.kind == ItemKind.EVENT_COUNTER
                                    val thumb = remember(event.eventImagePath) {
                                        EventImageStore.loadBitmap(event.eventImagePath)?.asImageBitmap()
                                    }
                                    val shape = RoundedCornerShape(22.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(shape)
                                            .background(palette.surface)
                                            .border(1.dp, palette.outline, shape)
                                            .clickable { selectEventAndFinish(event) }
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            val prefix = if (isEvent && event.eventEmoji.isNotBlank()) "${event.eventEmoji} " else ""
                                            Text(
                                                text = "$prefix${event.title.uppercase()}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.8.sp,
                                                color = palette.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Text(
                                                    text = snapshot.counterNumber,
                                                    fontSize = if (snapshot.counterNumber.length > 5) 22.sp else 28.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.textPrimary
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = snapshot.counterCaption,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textMuted,
                                                    modifier = Modifier.padding(bottom = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = "${if (isEvent) "Event" else "Task"} · ${event.targetDate.formatDisplay()}",
                                                fontSize = 11.sp,
                                                color = palette.textMuted
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .width(108.dp)
                                                .height(68.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(palette.surfaceContainer)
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
                                                    fontSize = 26.sp
                                                )
                                                else -> Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                                                    DotGridCanvas(
                                                        snapshot = snapshot,
                                                        enableGlow = state.widgetDotGlow,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { showCreator = true },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create New", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun selectEventAndFinish(event: CountdownEvent) {
        val repo = (application as DaysDotsApp).repository
        lifecycleScope.launch {
            repo.assignWidget(appWidgetId, event.id)
            WidgetUpdater.updateSingleWidget(this@WidgetConfigActivity, appWidgetId)
            MidnightScheduler.scheduleNextMidnight(this@WidgetConfigActivity)

            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(Activity.RESULT_OK, resultValue)
            finish()
        }
    }
}
