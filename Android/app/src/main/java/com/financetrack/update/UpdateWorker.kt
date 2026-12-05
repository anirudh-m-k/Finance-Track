package com.financetrack.update

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val info = UpdateChecker().latest()
            UpdateStore(applicationContext).save(info)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object UpdateScheduler {
    private const val WORK = "finance-track-update-check"
    fun schedule(context: Context) {
        val periodic = PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        val manager = WorkManager.getInstance(context)
        manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
        val now = OneTimeWorkRequestBuilder<UpdateWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        manager.enqueueUniqueWork("$WORK-now", ExistingWorkPolicy.KEEP, now)
    }
}
