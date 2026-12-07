package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.domain.model.ReportReason
import org.onmyway.project.data.remote.SafetyRemoteDataSource
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.SafetyRepository

class SafetyRepositoryImpl(
    private val remote: SafetyRemoteDataSource,
    private val chatRepository: ChatRepository,
    private val networkMonitor: NetworkMonitor,
    private val idGenerator: IdGenerator,
) : SafetyRepository {

    override suspend fun reportUser(
        reportedUserId: String,
        postId: String?,
        messageId: String?,
        reason: ReportReason,
        details: String?
    ): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.reportUser(reportedUserId, postId, messageId, reason, details)
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun blockUser(blockedUserId: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.blockUser(blockedUserId)
            chatRepository.refreshRooms()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun reportLostItem(bookingId: String, details: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            remote.reportLostItem(idGenerator.newId(), bookingId, details.trim())
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
