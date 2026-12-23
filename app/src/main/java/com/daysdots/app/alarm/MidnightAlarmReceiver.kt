package com.daysdots.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.daysdots.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MidnightAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != MidnightScheduler.ACTION_MIDNIGHT_TICK) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetUpdater.updateAllWidgets(appContext)
            } finally {
                // Always arm the next day's 00:00:05 tick
                MidnightScheduler.scheduleNextMidnight(appContext)
                pendingResult.finish()
            }
        }
    }
}
