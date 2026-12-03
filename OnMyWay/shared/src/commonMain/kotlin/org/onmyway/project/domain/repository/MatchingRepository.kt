package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.Flow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.model.FeedPost
import org.onmyway.project.domain.model.FeedSnapshot

interface MatchingRepository {
    fun observeFeed(filter: FeedFilter): Flow<FeedSnapshot>
    suspend fun refreshFeed(filter: FeedFilter, force: Boolean = false): AppResult<Unit>
    suspend fun getFeedPost(id: String): AppResult<FeedPost>
}
