package org.onmyway.project.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.LocalDataCleaner
import org.onmyway.project.data.remote.AccountRemoteDataSource
import org.onmyway.project.domain.repository.AccountRepository

class AccountRepositoryImpl(
    private val remote: AccountRemoteDataSource,
    private val supabase: SupabaseClient,
    private val localDataCleaner: LocalDataCleaner,
    private val networkMonitor: NetworkMonitor,
) : AccountRepository {

    override suspend fun deleteAccount(): AppResult<Unit> {
        if (!networkMonitor.isOnline.first()) return AppResult.Error(AppError.Offline)
        return try {
            val result = remote.deleteAccount()
            if (!result.deleted) {
                AppResult.Error(AppError.Unknown("delete_account_not_confirmed"))
            } else {
                // Nothing of the member may stay on this phone, including queued writes.
                localDataCleaner.clearAll()
                AppResult.Success(Unit)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            AppResult.Error(e.toAppError())
        }
    }

    override suspend fun endSessionAfterDeletion() {
        try {
            localDataCleaner.clearAll()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
        }
        // The login is gone on the server, so only the local session is cleared.
        supabase.auth.clearSession()
    }
}
