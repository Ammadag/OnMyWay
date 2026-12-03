package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.SeatRequest

interface SeatRequestRepository {
    fun observeIncoming(): Flow<List<SeatRequest>>
    fun observeOutgoing(): Flow<List<SeatRequest>>
    suspend fun refresh(): AppResult<Unit>
    suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<SeatRequest>
    suspend fun approve(requestId: String): AppResult<Booking>
    suspend fun reject(requestId: String): AppResult<Unit>
    suspend fun cancel(requestId: String): AppResult<Unit>
}
