package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Profile

interface ProfileRepository {
    fun getProfile(userId: String): Flow<AppResult<Profile>>
    suspend fun updateProfile(profile: Profile): AppResult<Unit>
}
