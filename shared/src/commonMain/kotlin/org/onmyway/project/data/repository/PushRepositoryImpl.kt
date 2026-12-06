package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.remote.PushRemoteDataSource
import org.onmyway.project.domain.repository.PushRepository
import org.onmyway.project.domain.service.PushTokenProvider

class PushRepositoryImpl(
    private val tokenProvider: PushTokenProvider,
    private val remote: PushRemoteDataSource,
    private val isSignedIn: () -> Boolean,
) : PushRepository {

    override suspend fun registerThisDevice(): AppResult<Unit> {
        val token = tokenProvider.currentToken() ?: return AppResult.Success(Unit)
        return registerToken(token)
    }

    override suspend fun registerToken(token: String): AppResult<Unit> {
        if (!isSignedIn() || token.isBlank()) return AppResult.Success(Unit)
        return runCatchingApp { remote.register(token, tokenProvider.platform) }
    }

    override suspend fun unregisterThisDevice(): AppResult<Unit> {
        val token = tokenProvider.currentToken() ?: return AppResult.Success(Unit)
        return runCatchingApp { remote.unregister(token) }
    }

    private suspend fun runCatchingApp(block: suspend () -> Unit): AppResult<Unit> = try {
        block()
        AppResult.Success(Unit)
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
