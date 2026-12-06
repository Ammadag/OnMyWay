package org.onmyway.project.data.sync

import kotlin.math.min

class RetryPolicy(
    private val baseDelaySeconds: Long = 30,
    private val maxDelaySeconds: Long = 3600,
    val maxAttempts: Int = 10,
) {
    fun nextDelaySeconds(attemptCount: Int, entityType: SyncEntityType? = null): Long {
        if (entityType == SyncEntityType.CHAT_MESSAGE) {
            return when (attemptCount) {
                1 -> 2L
                2 -> 5L
                3 -> 15L
                else -> 60L
            }
        }
        if (attemptCount <= 0) return baseDelaySeconds
        var delay = baseDelaySeconds
        repeat(attemptCount - 1) {
            delay = min(delay * 2, maxDelaySeconds)
        }
        return min(delay, maxDelaySeconds)
    }
}
