package com.edu.clearspend.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationSyncWorker(
    context: Context,
    parameters: WorkerParameters,
    private val runner: NotificationSyncRunner,
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = when (runner.run()) {
        NotificationSyncRunner.Outcome.DONE -> Result.success()
        NotificationSyncRunner.Outcome.RETRY -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}
