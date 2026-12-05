package org.onmyway.project.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import org.onmyway.project.sync.OmwBackgroundSyncWorker

class AndroidPlatformSyncScheduler(
    private val context: Context,
) : PlatformSyncScheduler {

    override fun schedulePeriodic() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<OmwBackgroundSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "omw_bg_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
