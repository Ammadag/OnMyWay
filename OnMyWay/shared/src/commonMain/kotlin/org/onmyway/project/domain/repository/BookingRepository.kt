package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Booking

interface BookingRepository {
    fun observeMyBookings(): Flow<List<Booking>>
    suspend fun refresh(): AppResult<Unit>
    suspend fun cancel(bookingId: String): AppResult<Unit>
}
