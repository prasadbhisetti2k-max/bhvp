package com.example.studyplanner.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.studyplanner.data.Repository

class DailyResetWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        Repository(applicationContext).resetDaily()
        return Result.success()
    }
}
