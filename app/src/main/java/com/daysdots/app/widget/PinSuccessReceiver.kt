package com.daysdots.app.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.daysdots.app.alarm.MidnightScheduler
import com.daysdots.app.data.CountdownRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Callback invoked by Android launchers when requestPinAppWidget() finishes placing
 * a widget. Locks the new appWidgetId permanently to the pinned Task/Event so each
 * home screen widget stays completely independent.
 */
class PinSuccessReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_PIN_COMPLETE = "com.daysdots.app.ACTION_PIN_COMPLETE"
        const val EXTRA_PIN_EVENT_ID = "extra_pin_event_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val eventId = intent.getStringExtra(EXTRA_PIN_EVENT_ID)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID || eventId.isNullOrBlank()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = CountdownRepository(appContext)
                repo.assignWidget(appWidgetId, eventId)
                WidgetUpdater.updateSingleWidget(appContext, appWidgetId)
                MidnightScheduler.scheduleNextMidnight(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
