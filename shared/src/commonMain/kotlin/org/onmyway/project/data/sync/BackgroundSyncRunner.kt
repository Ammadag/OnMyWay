package org.onmyway.project.data.sync

import kotlinx.coroutines.CancellationException
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SeatRequestRepository

/**
 * Runs the outbox once, for background workers (Android WorkManager, iOS background refresh).
 * Works in a cold process too: it drives [OutboxProcessor] directly instead of waking the
 * foreground [SyncCoordinator], which only runs while the UI is alive.
 */
class BackgroundSyncRunner(
    private val processor: OutboxProcessor,
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val bookingRepository: BookingRepository,
    private val commutePostRepository: CommutePostRepository,
) {
    suspend fun runSync(): AppResult<Unit> {
        if (authRepository.currentUserId() == null) return AppResult.Success(Unit)
        return try {
            var rounds = 0
            while (processor.processDue() > 0 && rounds++ < 20) {
                // keep sending until nothing is due
            }
            runCatching {
                chatRepository.refreshRooms()
                seatRequestRepository.refresh()
                bookingRepository.refresh()
                commutePostRepository.refreshMyPosts()
            }
            AppResult.Success(Unit)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            AppResult.Error(e.toAppError())
        }
    }
}
