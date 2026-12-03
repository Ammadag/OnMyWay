package org.onmyway.project.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import org.onmyway.project.data.sync.RetryPolicy

class RetryPolicyTest {
    @Test
    fun exponentialBackoffWithCap() {
        val policy = RetryPolicy(baseDelaySeconds = 30, maxDelaySeconds = 3600, maxAttempts = 10)
        assertEquals(30, policy.nextDelaySeconds(0))
        assertEquals(30, policy.nextDelaySeconds(1))
        assertEquals(60, policy.nextDelaySeconds(2))
        assertEquals(120, policy.nextDelaySeconds(3))
        assertEquals(240, policy.nextDelaySeconds(4))
        assertEquals(3600, policy.nextDelaySeconds(8))
    }
}
