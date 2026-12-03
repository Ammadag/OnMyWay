package org.onmyway.project.domain.model

import kotlin.time.Instant

data class FeedSnapshot(
    val posts: List<FeedPost>,
    val fetchedAt: Instant?,
    val isStale: Boolean,
)
