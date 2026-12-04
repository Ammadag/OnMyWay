package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Area

interface AreaRepository {
    fun observeAreas(): Flow<List<Area>>
    suspend fun refreshAreas(): AppResult<Unit>
}
