package org.onmyway.project.domain.repository

import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.ReportReason

interface SafetyRepository {
    suspend fun reportUser(
        reportedUserId: String,
        postId: String? = null,
        messageId: String? = null,
        reason: ReportReason,
        details: String? = null
    ): AppResult<Unit>

    suspend fun blockUser(blockedUserId: String): AppResult<Unit>
}
