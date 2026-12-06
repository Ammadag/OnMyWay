package org.onmyway.project.data.sync

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.PushRepository
import kotlin.concurrent.Volatile

/** Registers this device for push whenever a member is signed in (app start, sign-in, back online). */
class PushRegistrar(
    private val authRepository: AuthRepository,
    private val pushRepository: PushRepository,
    private val networkMonitor: NetworkMonitor,
    private val scope: CoroutineScope,
) {
    @Volatile private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            authRepository.session.collectLatest { session ->
                if (session is SessionState.SignedIn) {
                    register()
                    // Retry when the network comes back, in case the first attempt was offline.
                    networkMonitor.isOnline.distinctUntilChanged().drop(1).filter { it }.collect { register() }
                }
            }
        }
    }

    private suspend fun register() {
        val result = pushRepository.registerThisDevice()
        if (result is AppResult.Error) Logger.w { "Push registration failed: ${result.error}" }
    }
}
