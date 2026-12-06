package org.onmyway.project.core.push

import org.onmyway.project.domain.service.PushTokenProvider

/** iOS push needs an Apple push key and the Firebase iOS SDK; until then this phone has no token. */
class IosPushTokenProvider : PushTokenProvider {
    override val platform: String = "ios"
    override suspend fun currentToken(): String? = IosPushBridge.currentToken
}
