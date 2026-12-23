package com.daysdots.app

import android.app.Application
import com.daysdots.app.alarm.MidnightScheduler
import com.daysdots.app.data.CountdownRepository

class DaysDotsApp : Application() {
    lateinit var repository: CountdownRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = CountdownRepository(this)
        // Ensure daily midnight refresh is always armed on cold start
        MidnightScheduler.scheduleNextMidnight(this)
    }
}
