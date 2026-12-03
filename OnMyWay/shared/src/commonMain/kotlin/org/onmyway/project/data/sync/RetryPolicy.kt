package org.onmyway.project.data.sync

import kotlin.math.min

class RetryPolicy(
    private val baseDelaySeconds: Long = 30,
    private val maxDelaySeconds: Long = 3600,
    val maxAttempts: Int = 10,
) {
    fun nextDelaySeconds(attemptCount: Int): Long {
        if (attemptCount <= 0) return baseDelaySeconds
        var delay = baseDelaySeconds
        repeat(attemptCount - 1) {
            delay = min(delay * 2, maxDelaySeconds)
        }
        return min(delay, maxDelaySeconds)
    }
}
