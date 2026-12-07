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

    /**
     * Reports an item left behind on a booking (also when the other member deleted their account).
     * Our support team follows up; the other member's contact details are never shown. Online only.
     */
    suspend fun reportLostItem(bookingId: String, details: String): AppResult<Unit>
}
