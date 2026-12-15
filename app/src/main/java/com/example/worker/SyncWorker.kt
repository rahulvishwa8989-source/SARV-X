package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.SarvXApplication

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SarvXApplication
        return try {
            app.container.repository.syncPendingQueueOnce()
            val remaining = app.container.database.sarvXDao().getPendingSubmissionsOnce()
            if (remaining.isEmpty()) Result.success() else Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
