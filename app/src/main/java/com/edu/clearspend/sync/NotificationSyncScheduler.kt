package com.edu.clearspend.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.edu.core.domain.storage.UserDataCache
import java.util.concurrent.TimeUnit

/** Schedules the background sync; [clear] (sign-out) stops it and removes posted notifications. */
interface NotificationSyncScheduler : UserDataCache {
    fun schedule()
}

private const val PERIODIC_WORK = "notification_sync"
private const val ONE_OFF_WORK = "notification_sync_now"

/** PSD2 allows 4 unattended reads a day, hence 6 hours. */
private const val PERIOD_HOURS = 6L

class WorkManagerSyncScheduler(
    private val context: Context,
    private val notifier: SystemNotifier,
) : NotificationSyncScheduler {

    /** One immediate run per process; the periodic one is kept as already scheduled. */
    private var ranThisProcess = false

    override fun schedule() {
        val workManager = WorkManager.getInstance(context)
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<NotificationSyncWorker>(PERIOD_HOURS, TimeUnit.HOURS)
                .setInitialDelay(PERIOD_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build(),
        )
        if (!ranThisProcess) {
            ranThisProcess = true
            workManager.enqueueUniqueWork(
                ONE_OFF_WORK,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<NotificationSyncWorker>().setConstraints(constraints).build(),
            )
        }
    }

    override suspend fun clear() {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelUniqueWork(PERIODIC_WORK)
        workManager.cancelUniqueWork(ONE_OFF_WORK)
        notifier.cancelAll()
        ranThisProcess = false
    }
}
