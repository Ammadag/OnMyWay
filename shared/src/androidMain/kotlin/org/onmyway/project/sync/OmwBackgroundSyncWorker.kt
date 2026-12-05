package org.onmyway.project.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.data.sync.BackgroundSyncRunner

class OmwBackgroundSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val runner: BackgroundSyncRunner by inject()

    override suspend fun doWork(): Result {
        return when (runner.runSync()) {
            is AppResult.Success -> Result.success()
            is AppResult.Error -> Result.retry()
        }
    }
}
