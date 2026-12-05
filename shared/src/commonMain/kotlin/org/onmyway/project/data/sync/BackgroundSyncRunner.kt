package org.onmyway.project.data.sync

import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.repository.SyncRepository

class BackgroundSyncRunner(
    private val syncRepository: SyncRepository,
    private val chatRepository: ChatRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val bookingRepository: BookingRepository,
    private val commutePostRepository: CommutePostRepository,
) {
    suspend fun runSync(): AppResult<Unit> {
        val outboxResult = syncRepository.processOutbox()
        runCatching {
            chatRepository.refreshRooms()
            seatRequestRepository.refresh()
            bookingRepository.refresh()
            commutePostRepository.refreshMyPosts()
        }
        return outboxResult
    }
}
