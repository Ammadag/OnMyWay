package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus

interface CommutePostRepository {
    fun observeMyPosts(): Flow<List<CommutePost>>
    fun observeMyPost(id: String): Flow<CommutePost?>
    suspend fun createPost(draft: CommutePostDraft): AppResult<String>
    suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit>
    suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit>
    suspend fun deletePost(id: String): AppResult<Unit>
    suspend fun refreshMyPosts(): AppResult<Unit>
}
