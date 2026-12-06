package org.onmyway.project.domain.repository

import org.onmyway.project.core.common.AppResult

/** Links this device to the signed-in member so the server can send push notifications. */
interface PushRepository {
    /** Registers the device's current token for the signed-in member. No-op when there is no token. */
    suspend fun registerThisDevice(): AppResult<Unit>

    /** Registers a token the platform just handed us (it can change at any time). */
    suspend fun registerToken(token: String): AppResult<Unit>

    /** Removes this device's token so a signed-out phone stops receiving the member's notifications. */
    suspend fun unregisterThisDevice(): AppResult<Unit>
}
