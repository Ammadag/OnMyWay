package org.onmyway.project.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.LocalDataCleaner
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.PushRepository

class AuthRepositoryImpl(
    private val supabase: SupabaseClient,
    private val localDataCleaner: LocalDataCleaner,
    private val pushRepository: () -> PushRepository,
) : AuthRepository {
    override val session: Flow<SessionState> = supabase.auth.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Authenticated -> status.session.user?.id?.let { SessionState.SignedIn(it) } ?: SessionState.Unknown
                is SessionStatus.NotAuthenticated -> SessionState.SignedOut
                is SessionStatus.RefreshFailure ->
                    supabase.auth.currentUserOrNull()?.id?.let { SessionState.SignedIn(it) } ?: SessionState.Unknown
                SessionStatus.Initializing -> SessionState.Unknown
            }
        }
        .distinctUntilChanged()

    override fun currentUserId(): String? = supabase.auth.currentUserOrNull()?.id

    override suspend fun signOut(): AppResult<Unit> = try {
        // Stop this phone receiving the member's notifications (best effort; needs the session).
        pushRepository().unregisterThisDevice()
        supabase.auth.signOut()
        localDataCleaner.clearAll()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
