package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.CommutePost

interface CommutePostRepository {
    fun getPosts(): Flow<AppResult<List<CommutePost>>>
    fun getPost(id: String): Flow<AppResult<CommutePost>>
    suspend fun createPost(post: CommutePost): AppResult<Unit>
    suspend fun updatePost(post: CommutePost): AppResult<Unit>
    suspend fun deletePost(id: String): AppResult<Unit>
}
