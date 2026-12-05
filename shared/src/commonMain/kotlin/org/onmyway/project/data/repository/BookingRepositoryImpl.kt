package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.BookingDao
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntity
import org.onmyway.project.data.remote.BookingRemoteDataSource
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.CommutePostRepository

class BookingRepositoryImpl(
    private val dao: BookingDao,
    private val remote: BookingRemoteDataSource,
    private val networkMonitor: NetworkMonitor,
    private val commutePostRepository: CommutePostRepository,
) : BookingRepository {

    override fun observeMyBookings(): Flow<List<Booking>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(): AppResult<Unit> = try {
        val dtos = remote.mine()
        val entities = dtos.map { it.toEntity() }
        dao.deleteAll()
        dao.upsertAll(entities)
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun cancel(bookingId: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.cancel(bookingId)
            refresh()
            commutePostRepository.refreshMyPosts()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
