package com.daysdots.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.daysdots.app.alarm.MidnightScheduler
import com.daysdots.app.data.CountdownRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseDaysDotsWidgetProvider(
    private val fallbackWidthDp: Int,
    private val fallbackHeightDp: Int
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { id ->
                    WidgetUpdater.updateSingleWidget(appContext, id, fallbackWidthDp, fallbackHeightDp)
                }
            } finally {
                MidnightScheduler.scheduleNextMidnight(appContext)
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateSingleWidget(appContext, appWidgetId, fallbackWidthDp, fallbackHeightDp)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                CountdownRepository(appContext).removeWidgets(appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        MidnightScheduler.scheduleNextMidnight(context)
    }
}

class DaysDotsWidget2x2Provider : BaseDaysDotsWidgetProvider(156, 156)
class DaysDotsWidget2x4Provider : BaseDaysDotsWidgetProvider(156, 304)
class DaysDotsWidget4x2Provider : BaseDaysDotsWidgetProvider(320, 156)
class DaysDotsWidget4x4Provider : BaseDaysDotsWidgetProvider(320, 310)
class DaysDotsWidget6x2Provider : BaseDaysDotsWidgetProvider(470, 156)
class DaysDotsWidget6x4Provider : BaseDaysDotsWidgetProvider(470, 310)
class DaysDotsWidget8x2Provider : BaseDaysDotsWidgetProvider(620, 156)
class DaysDotsWidget8x4Provider : BaseDaysDotsWidgetProvider(620, 310)
class DaysDotsWidget10x2Provider : BaseDaysDotsWidgetProvider(760, 156)
class DaysDotsWidget10x4Provider : BaseDaysDotsWidgetProvider(760, 310)
class DaysDotsWidget10x6Provider : BaseDaysDotsWidgetProvider(760, 460)
class DaysDotsWidget12x4Provider : BaseDaysDotsWidgetProvider(900, 310)
