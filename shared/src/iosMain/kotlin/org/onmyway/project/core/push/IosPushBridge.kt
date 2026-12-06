package org.onmyway.project.core.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.PushRepository
import org.onmyway.project.feature.chat.presentation.CurrentChatRoomTracker
import org.onmyway.project.navigation.NotificationRouter

object IosPushBridge : KoinComponent {
    private val pushRepository: PushRepository by inject()
    private val notificationRouter: NotificationRouter by inject()
    private val authRepository: AuthRepository by inject()

    var currentToken: String? = null
        private set

    fun onNewToken(token: String) {
        currentToken = token
        CoroutineScope(Dispatchers.IO).launch {
            pushRepository.registerToken(token)
        }
    }

    /** Same rule as Android: no banner for the chat that is open on screen. */
    fun shouldShowInForeground(userInfo: Map<String, String>): Boolean {
        val roomId = userInfo["room_id"] ?: return true
        return roomId != CurrentChatRoomTracker.currentRoomId.value
    }

    fun onNotificationTapped(userInfo: Map<String, String>) {
        notificationRouter.open(userInfo)
    }

    fun doAfterSignIn(action: () -> Unit) {
        CoroutineScope(Dispatchers.Main).launch {
            authRepository.session.filterIsInstance<SessionState.SignedIn>().first()
            action()
        }
    }
}
