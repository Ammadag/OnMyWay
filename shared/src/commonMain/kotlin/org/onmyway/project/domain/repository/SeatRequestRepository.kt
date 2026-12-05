package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.SeatRequest

interface SeatRequestRepository {
    fun observeIncoming(): Flow<List<SeatRequest>>          // pending first, then newest
    fun observeOutgoing(): Flow<List<SeatRequest>>          // newest first
    fun observeMyRequestFor(postId: String): Flow<SeatRequest?> // my newest outgoing request for that post, any status
    suspend fun refresh(): AppResult<Unit>
    suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<Unit>   // online-only
    suspend fun approve(requestId: String): AppResult<String>   // online-only; returns chat room id
    suspend fun reject(requestId: String): AppResult<Unit>      // online-only
    suspend fun cancel(requestId: String): AppResult<Unit>      // online-only
}
