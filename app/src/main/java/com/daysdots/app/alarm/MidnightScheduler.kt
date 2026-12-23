package com.daysdots.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.ZoneId

object MidnightScheduler {

    const val ACTION_MIDNIGHT_TICK = "com.daysdots.app.ACTION_MIDNIGHT_TICK"
    private const val REQUEST_CODE = 1001

    /**
     * Computes the epoch millis for the next local 00:00:05 AM.
     * Adding a 5-second buffer ensures LocalDate.now() has cleanly rolled over.
     */
    fun nextMidnightTriggerMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val nextDate = LocalDate.now(zoneId).plusDays(1)
        return nextDate
            .atTime(0, 0, 5)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    /**
     * Returns true if the system allows exact alarms on Android 12+.
     */
    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * Schedules the daily midnight refresh alarm.
     * Uses setExactAndAllowWhileIdle when permitted, falling back to setAndAllowWhileIdle.
     */
    fun scheduleNextMidnight(context: Context): Boolean {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return false

        val intent = Intent(appContext, MidnightAlarmReceiver::class.java).apply {
            action = ACTION_MIDNIGHT_TICK
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMs = nextMidnightTriggerMillis()
        alarmManager.cancel(pendingIntent)

        return if (alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
                true
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
                false
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                pendingIntent
            )
            false
        }
    }
}
