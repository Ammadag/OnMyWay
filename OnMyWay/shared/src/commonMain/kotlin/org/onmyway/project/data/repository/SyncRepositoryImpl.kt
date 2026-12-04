package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.sync.SyncCoordinator
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.SyncRepository

class SyncRepositoryImpl(
    private val syncOutboxDao: SyncOutboxDao,
    private val myCommutePostDao: MyCommutePostDao,
    private val coordinator: SyncCoordinator,
    private val clock: Clock = Clock.System,
) : SyncRepository {

    override val pendingCount: Flow<Int> = syncOutboxDao.observeOpenCount()

    override suspend fun processOutbox(): AppResult<Unit> = try {
        coordinator.requestSync()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun retryFailed(entityId: String): AppResult<Unit> = try {
        val now = clock.now()
        syncOutboxDao.retryFailed(entityId, now)
        myCommutePostDao.updateSyncStatus(entityId, SyncStatus.PENDING)
        coordinator.requestSync()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
