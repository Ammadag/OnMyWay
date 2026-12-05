package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.core.common.distanceMeters
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.AreaDao
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntity
import org.onmyway.project.data.remote.AreaRemoteDataSource
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.repository.AreaRepository

class AreaRepositoryImpl(
    private val areaDao: AreaDao,
    private val remoteDataSource: AreaRemoteDataSource,
    private val clock: Clock = Clock.System,
) : AreaRepository {

    override fun observeAreas(): Flow<List<Area>> =
        areaDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun refreshAreas(): AppResult<Unit> = try {
        val dtos = remoteDataSource.fetchAreas()
        if (dtos.isNotEmpty()) {
            val now = clock.now()
            areaDao.upsertAll(dtos.map { it.toEntity(now) })
            areaDao.deleteNotIn(dtos.map { it.id })
        }
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun nearestArea(point: GeoPoint, maxMeters: Int): Area? {
        val areas = observeAreas().first()
        val closest = areas.map { area ->
            area to distanceMeters(point, area.point)
        }.minByOrNull { it.second } ?: return null

        return if (closest.second <= maxMeters) closest.first else null
    }
}
