package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.SessionState

interface AuthRepository {
    val session: Flow<SessionState>
    suspend fun signInWithGoogle(): AppResult<Unit>
    suspend fun signInWithApple(): AppResult<Unit>
    suspend fun signOut(): AppResult<Unit>
}
