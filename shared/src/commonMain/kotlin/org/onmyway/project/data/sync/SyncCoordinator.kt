package org.onmyway.project.data.sync

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import kotlin.concurrent.Volatile

class SyncCoordinator(
    private val processor: OutboxProcessor,
    private val networkMonitor: NetworkMonitor,
    private val authRepository: AuthRepository,
    private val scope: CoroutineScope,
) {
    private val wake = Channel<Unit>(Channel.CONFLATED)
    @Volatile private var started = false

    fun requestSync() {
        wake.trySend(Unit)
    }

    fun start() {
        if (started) return
        started = true

        scope.launch {
            try {
                processor.recoverAfterRestart()
            } catch (e: Throwable) {
                Logger.e(e) { "Error recovering outbox after restart" }
            }

            networkMonitor.isOnline.onEach { isOnline ->
                if (isOnline) {
                    try {
                        processor.retryAllRetryableNow(SyncEntityType.CHAT_MESSAGE)
                    } catch (e: Throwable) {
                        Logger.e(e) { "Error advancing chat message outbox" }
                    }
                    requestSync()
                }
            }.launchIn(scope)

            authRepository.session.onEach { session ->
                if (session is SessionState.SignedIn) requestSync()
            }.launchIn(scope)

            scope.launch {
                while (true) {
                    delay(60000)
                    requestSync()
                }
            }

            for (unit in wake) {
                try {
                    val isOnline = networkMonitor.isOnline.first()
                    val isSignedIn = authRepository.session.first() is SessionState.SignedIn
                    if (isOnline && isSignedIn) {
                        while (processor.processDue() > 0) {
                            // loop until 0 due items
                        }
                    }
                } catch (e: Throwable) {
                    Logger.e(e) { "Error during sync processing" }
                }
            }
        }
    }
}
