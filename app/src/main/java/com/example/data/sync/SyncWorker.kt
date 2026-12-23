package com.example.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AwiemsApplication

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AwiemsApplication ?: return Result.failure()
        val syncResult = app.container.syncManager.flushPendingQueue()
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }
}
