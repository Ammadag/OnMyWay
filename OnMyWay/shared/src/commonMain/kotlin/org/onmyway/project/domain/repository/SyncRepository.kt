package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult

interface SyncRepository {
    val pendingCount: Flow<Int>
    suspend fun processOutbox(): AppResult<Unit>
    suspend fun retryFailed(entityId: String): AppResult<Unit>
}
