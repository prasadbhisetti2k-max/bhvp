package com.example.studyplanner

import android.app.Application
import androidx.work.*
import com.example.studyplanner.worker.DailyResetWorker
import java.time.*
import java.util.concurrent.TimeUnit

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val now = LocalDateTime.now()
        val delay = Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMinutes() + 1
        val req = PeriodicWorkRequestBuilder<DailyResetWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("daily_reset", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}
