package com.daysdots.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.daysdots.app.MainActivity
import com.daysdots.app.R
import com.daysdots.app.data.AppState
import com.daysdots.app.data.CountdownRepository
import com.daysdots.app.data.EventImageStore
import com.daysdots.app.data.ItemKind
import com.daysdots.app.data.ThemeMode
import com.daysdots.app.data.WidgetBgPreset
import com.daysdots.app.data.formatCompact
import com.daysdots.app.data.formatDisplay
import kotlin.math.roundToInt

object WidgetUpdater {

    private val providers = listOf(
        DaysDotsWidget2x2Provider::class.java to Pair(156, 156),
        DaysDotsWidget2x4Provider::class.java to Pair(156, 304),
        DaysDotsWidget4x2Provider::class.java to Pair(320, 156),
        DaysDotsWidget4x4Provider::class.java to Pair(320, 310),
        DaysDotsWidget6x2Provider::class.java to Pair(470, 156),
        DaysDotsWidget6x4Provider::class.java to Pair(470, 310),
        DaysDotsWidget8x2Provider::class.java to Pair(620, 156),
        DaysDotsWidget8x4Provider::class.java to Pair(620, 310),
        DaysDotsWidget10x2Provider::class.java to Pair(760, 156),
        DaysDotsWidget10x4Provider::class.java to Pair(760, 310),
        DaysDotsWidget10x6Provider::class.java to Pair(760, 460),
        DaysDotsWidget12x4Provider::class.java to Pair(900, 310)
    )

    suspend fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val repository = CountdownRepository(appContext)
        val state = repository.getState()

        providers.forEach { (providerClass, fallbackSizeDp) ->
            val ids = manager.getAppWidgetIds(ComponentName(appContext, providerClass))
            ids.forEach { id ->
                val event = repository.resolveAndClaimEventForWidget(id)
                val options = manager.getAppWidgetOptions(id)
                updateWidget(
                    context = appContext,
                    manager = manager,
                    appWidgetId = id,
                    options = options,
                    state = state,
                    event = event,
                    fallbackWidthDp = fallbackSizeDp.first,
                    fallbackHeightDp = fallbackSizeDp.second
                )
            }
        }
    }

    /**
     * Refreshes ONLY the home screen widgets explicitly bound to [eventId].
     * All other widgets on the home screen remain completely untouched.
     */
    suspend fun updateWidgetsForEvent(context: Context, eventId: String) {
        val appContext = context.applicationContext
        val repository = CountdownRepository(appContext)
        val targetIds = repository.widgetIdsForEvent(eventId).toSet()
        if (targetIds.isEmpty()) return

        val manager = AppWidgetManager.getInstance(appContext)
        val state = repository.getState()
        providers.forEach { (providerClass, fallbackSizeDp) ->
            val ids = manager.getAppWidgetIds(ComponentName(appContext, providerClass))
            ids.forEach { id ->
                if (id in targetIds) {
                    val event = repository.resolveAndClaimEventForWidget(id)
                    val options = manager.getAppWidgetOptions(id)
                    updateWidget(
                        context = appContext,
                        manager = manager,
                        appWidgetId = id,
                        options = options,
                        state = state,
                        event = event,
                        fallbackWidthDp = fallbackSizeDp.first,
                        fallbackHeightDp = fallbackSizeDp.second
                    )
                }
            }
        }
    }

    suspend fun updateSingleWidget(
        context: Context,
        appWidgetId: Int,
        fallbackWidthDp: Int = 156,
        fallbackHeightDp: Int = 156
    ) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val repository = CountdownRepository(appContext)
        val state = repository.getState()
        val event = repository.resolveAndClaimEventForWidget(appWidgetId)
        val options = manager.getAppWidgetOptions(appWidgetId)
        updateWidget(appContext, manager, appWidgetId, options, state, event, fallbackWidthDp, fallbackHeightDp)
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle?,
        state: AppState,
        event: com.daysdots.app.data.CountdownEvent?,
        fallbackWidthDp: Int,
        fallbackHeightDp: Int,
        qualityScale: Float = 1.0f
    ) {
        val isDark = when (state.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightFlags == Configuration.UI_MODE_NIGHT_YES
            }
        }

        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val optMinW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)?.takeIf { it > 0 }
        val optMaxW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)?.takeIf { it > 0 }
        val optMinH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)?.takeIf { it > 0 }
        val optMaxH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)?.takeIf { it > 0 }

        val minWidthDp = (if (isLandscape) optMaxW ?: optMinW else optMinW) ?: fallbackWidthDp
        val minHeightDp = (if (isLandscape) optMinH else optMaxH ?: optMinH) ?: fallbackHeightDp
        val ratio = minWidthDp.toFloat() / minHeightDp.coerceAtLeast(1).toFloat()

        val isWideLayout = minWidthDp >= 240 && ratio >= 1.42f
        val isUltraWide = minWidthDp >= 560 && isWideLayout
        val isTabletWide = minWidthDp >= 400 && isWideLayout
        val isLargeLayout = minWidthDp >= 240 && minHeightDp >= 230 && !isWideLayout
        val isTabletXL = minWidthDp >= 400 && minHeightDp >= 230 && !isWideLayout
        val isTallPortrait = minWidthDp < 220 && minHeightDp >= 230
        val isCompactSquare = minWidthDp < 220 && minHeightDp < 220

        val layoutId = if (isWideLayout) R.layout.widget_days_dots_wide else R.layout.widget_days_dots_vertical
        val views = RemoteViews(context.packageName, layoutId)
        val density = context.resources.displayMetrics.density

        val photoBitmap = event?.let { EventImageStore.loadBitmap(it.eventImagePath) }
        val hasPhoto = photoBitmap != null

        val bgPreset = event?.bgPreset ?: WidgetBgPreset.AUTO
        val cardFillColor = bgPreset.resolveColor(
            isDark = isDark,
            opacity = state.widgetBgOpacity,
            customRgb = event?.customBgColorRgb,
            systemSeedArgb = null
        )

        val bgBitmap = DotGridRenderer.renderCardBackground(
            widthPx = (minWidthDp * density).roundToInt(),
            heightPx = (minHeightDp * density).roundToInt(),
            cornerRadiusPx = state.widgetCornerRadiusDp * density,
            fillColorArgb = cardFillColor,
            isDark = isDark,
            showBorder = state.widgetShowBorder,
            photoBitmap = photoBitmap,
            photoScrim = event?.eventImageScrim ?: 0.48f,
            qualityScale = qualityScale
        )
        photoBitmap?.recycle()
        views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

        val lum = (0.299 * Color.red(cardFillColor) +
            0.587 * Color.green(cardFillColor) +
            0.114 * Color.blue(cardFillColor)) / 255.0
        val effectiveDarkCard = hasPhoto || if (state.widgetBgOpacity < 0.48f) isDark else lum < 0.56

        val primaryText = if (effectiveDarkCard) 0xFFF7F8FA.toInt() else 0xFF141820.toInt()
        val secondaryText = if (effectiveDarkCard) 0xCCF7F8FA.toInt() else 0xA6141820.toInt()
        val subtleText = if (effectiveDarkCard) 0x99F7F8FA.toInt() else 0x78141820.toInt()

        views.setTextColor(R.id.widget_title, secondaryText)
        views.setTextColor(R.id.widget_counter, primaryText)
        views.setTextColor(R.id.widget_caption, subtleText)
        views.setTextColor(R.id.widget_meta, subtleText)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (event != null) {
                putExtra(MainActivity.EXTRA_EVENT_ID, event.id)
                putExtra(MainActivity.EXTRA_ITEM_KIND, event.kind.name)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

        if (event == null) {
            views.setTextViewText(R.id.widget_title, "DODGET")
            views.setTextViewText(R.id.widget_counter, "—")
            views.setTextViewText(R.id.widget_caption, "TAP TO ADD")
            views.setViewVisibility(R.id.widget_meta, View.GONE)
            views.setViewVisibility(R.id.widget_dot_grid, View.INVISIBLE)
            manager.updateAppWidget(appWidgetId, views)
            return
        }

        val snapshot = event.snapshot()
        val isEvent = event.kind == ItemKind.EVENT_COUNTER
        val titlePrefix = if (isEvent && event.eventEmoji.isNotBlank()) "${event.eventEmoji} " else ""
        views.setViewVisibility(R.id.widget_title, if (event.showTitle) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.widget_title, "$titlePrefix${event.title.uppercase()}")
        views.setTextViewText(R.id.widget_counter, snapshot.counterNumber)
        views.setTextViewText(R.id.widget_caption, snapshot.counterCaption)

        val metaParts = mutableListOf<String>()
        if (isEvent && event.eventSubtitle.isNotBlank() && !isCompactSquare) {
            metaParts += event.eventSubtitle
        }
        if (event.showTargetDate) {
            metaParts += if (isWideLayout || isLargeLayout || isTabletXL) {
                event.targetDate.formatDisplay()
            } else {
                event.targetDate.formatCompact()
            }
        }
        if (event.showProgress && !(isEvent && !event.eventShowDots)) {
            metaParts += "${snapshot.percentComplete}%"
        }
        val metaText = metaParts.joinToString(" · ")

        // Adjust counter text size neatly when displaying multi-character styles like "1M 29D"
        val textScaleFactor = when {
            snapshot.counterNumber.length >= 7 -> 0.68f
            snapshot.counterNumber.length >= 5 -> 0.78f
            else -> 1.0f
        }

        when {
            isUltraWide -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 52f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 13f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.widget_meta, TypedValue.COMPLEX_UNIT_SP, 12f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            isTabletWide -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 46f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 12f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.widget_meta, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            isWideLayout -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 38f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 10f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            isTabletXL -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 52f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 14f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 12f)
                views.setTextViewTextSize(R.id.widget_meta, TypedValue.COMPLEX_UNIT_SP, 12f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            isLargeLayout -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 44f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 13f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            isTallPortrait -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 34f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 10f)
                views.setTextViewText(R.id.widget_meta, metaText)
                views.setViewVisibility(R.id.widget_meta, if (metaText.isNotEmpty()) View.VISIBLE else View.GONE)
            }
            else -> {
                views.setTextViewTextSize(R.id.widget_counter, TypedValue.COMPLEX_UNIT_SP, 28f * textScaleFactor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.widget_caption, TypedValue.COMPLEX_UNIT_SP, 9f)
                views.setViewVisibility(
                    R.id.widget_meta,
                    if (isCompactSquare || metaText.isEmpty()) View.GONE else View.VISIBLE
                )
                views.setTextViewText(R.id.widget_meta, metaText)
            }
        }

        val showDots = if (isEvent) event.eventShowDots else true
        if (!showDots) {
            views.setViewVisibility(R.id.widget_dot_grid, View.GONE)
        } else {
            val gridWidthDp: Int
            val gridHeightDp: Int
            when {
                isUltraWide -> {
                    gridWidthDp = (minWidthDp * 0.64f).roundToInt().coerceAtLeast(220)
                    gridHeightDp = (minHeightDp - 28).coerceAtLeast(80)
                }
                isTabletWide -> {
                    gridWidthDp = (minWidthDp * 0.60f).roundToInt().coerceAtLeast(180)
                    gridHeightDp = (minHeightDp - 28).coerceAtLeast(80)
                }
                isWideLayout -> {
                    gridWidthDp = (minWidthDp * 0.56f).roundToInt().coerceAtLeast(112)
                    gridHeightDp = (minHeightDp - 28).coerceAtLeast(76)
                }
                isTabletXL -> {
                    gridWidthDp = (minWidthDp - 36).coerceAtLeast(240)
                    gridHeightDp = (minHeightDp - 132).coerceAtLeast(120)
                }
                isLargeLayout -> {
                    gridWidthDp = (minWidthDp - 32).coerceAtLeast(160)
                    gridHeightDp = (minHeightDp - 118).coerceAtLeast(120)
                }
                isTallPortrait -> {
                    gridWidthDp = (minWidthDp - 28).coerceAtLeast(92)
                    gridHeightDp = (minHeightDp - 96).coerceAtLeast(140)
                }
                else -> {
                    gridWidthDp = (minWidthDp - 28).coerceAtLeast(88)
                    gridHeightDp = (minHeightDp - 78).coerceAtLeast(56)
                }
            }

            val bitmap = DotGridRenderer.renderBitmap(
                snapshot = snapshot,
                targetWidthPx = (gridWidthDp * density).roundToInt(),
                targetHeightPx = (gridHeightDp * density).roundToInt(),
                isDark = effectiveDarkCard,
                enableGlow = state.widgetDotGlow,
                qualityScale = qualityScale
            )
            views.setViewVisibility(R.id.widget_dot_grid, View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_dot_grid, bitmap)
        }

        views.setContentDescription(
            R.id.widget_root,
            "${event.title}: ${snapshot.counterNumber} ${snapshot.counterCaption.lowercase()}"
        )

        try {
            manager.updateAppWidget(appWidgetId, views)
        } catch (_: Throwable) {
            if (qualityScale > 0.6f) {
                updateWidget(
                    context = context,
                    manager = manager,
                    appWidgetId = appWidgetId,
                    options = options,
                    state = state,
                    event = event,
                    fallbackWidthDp = fallbackWidthDp,
                    fallbackHeightDp = fallbackHeightDp,
                    qualityScale = 0.55f
                )
            }
        }
    }
}
