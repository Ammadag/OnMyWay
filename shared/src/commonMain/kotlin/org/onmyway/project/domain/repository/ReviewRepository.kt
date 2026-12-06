package org.onmyway.project.domain.repository

import org.onmyway.project.core.common.AppResult
import kotlinx.datetime.LocalDate
import org.onmyway.project.domain.model.ReviewItem

/** Verification review. Online only; the server checks that the caller is a reviewer. */
interface ReviewRepository {
    /** False when offline, signed out or not a reviewer. */
    suspend fun isReviewer(): Boolean
    suspend fun queue(): AppResult<List<ReviewItem>>
    /** Short-lived link to a private document image. */
    suspend fun documentUrl(path: String): AppResult<String>
    /** [expiresOn] is required for a driving licence (the date printed on it). */
    suspend fun approve(id: String, expiresOn: LocalDate? = null): AppResult<Unit>
    suspend fun reject(id: String, reason: String): AppResult<Unit>
}
