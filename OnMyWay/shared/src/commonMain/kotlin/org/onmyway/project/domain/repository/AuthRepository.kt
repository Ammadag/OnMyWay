package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult

interface AuthRepository {
    val isAuthenticated: Flow<Boolean>
    suspend fun signInWithGoogle(): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
}
