package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Profile

interface ProfileRepository {
    fun observeProfile(userId: String): Flow<Profile?>
    suspend fun refreshProfile(userId: String): AppResult<Unit>
    suspend fun updateMyProfile(displayName: String, bio: String?): AppResult<Unit>
}
