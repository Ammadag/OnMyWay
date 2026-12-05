package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.SeatRequestDao
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntity
import org.onmyway.project.data.remote.SeatRequestRemoteDataSource
import org.onmyway.project.domain.model.SeatRequest
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SeatRequestRepository

class SeatRequestRepositoryImpl(
    private val dao: SeatRequestDao,
    private val remote: SeatRequestRemoteDataSource,
    private val networkMonitor: NetworkMonitor,
    private val idGenerator: IdGenerator,
    private val bookingRepository: BookingRepository,
    private val commutePostRepository: CommutePostRepository,
) : SeatRequestRepository {

    override fun observeIncoming(): Flow<List<SeatRequest>> =
        dao.observeIncoming().map { list -> list.map { it.toDomain() } }

    override fun observeOutgoing(): Flow<List<SeatRequest>> =
        dao.observeOutgoing().map { list -> list.map { it.toDomain() } }

    override fun observeMyRequestFor(postId: String): Flow<SeatRequest?> =
        dao.observeLatestOutgoingFor(postId).map { it?.toDomain() }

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

    override suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val reqId = idGenerator.newId()
            remote.request(reqId, postId, seats, message)
            refresh()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun approve(requestId: String): AppResult<String> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val roomId = remote.approve(requestId)
            refresh()
            bookingRepository.refresh()
            commutePostRepository.refreshMyPosts()
            AppResult.Success(roomId)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun reject(requestId: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.reject(requestId)
            refresh()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun cancel(requestId: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.cancel(requestId)
            refresh()
            bookingRepository.refresh()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
