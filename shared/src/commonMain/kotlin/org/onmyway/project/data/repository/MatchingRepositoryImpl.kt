package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.FeedDao
import org.onmyway.project.data.local.entity.FeedQueryEntity
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.remote.MatchingRemoteDataSource
import org.onmyway.project.data.remote.toDomain
import org.onmyway.project.data.remote.toEntity
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.model.FeedPost
import org.onmyway.project.domain.model.FeedSnapshot
import org.onmyway.project.domain.repository.MatchingRepository

class MatchingRepositoryImpl(
    private val feedDao: FeedDao,
    private val remoteDataSource: MatchingRemoteDataSource,
    private val clock: Clock = Clock.System,
) : MatchingRepository {

    override fun observeFeed(filter: FeedFilter): Flow<FeedSnapshot> {
        val key = filter.cacheKey()
        return combine(
            feedDao.observePosts(key),
            feedDao.observeQuery(key)
        ) { posts, query ->
            val now = clock.now()
            val fetchedAt = query?.fetchedAt
            val isStale = fetchedAt == null || (now - fetchedAt).inWholeSeconds > (query.staleAfterSeconds)
            FeedSnapshot(
                posts = posts.map { it.toDomain() },
                fetchedAt = fetchedAt,
                isStale = isStale,
            )
        }
    }

    override suspend fun refreshFeed(filter: FeedFilter, force: Boolean): AppResult<Unit> = try {
        val key = filter.cacheKey()
        val now = clock.now()

        if (!force) {
            val query = feedDao.observeQuery(key).firstOrNull()
            if (query != null && (now - query.fetchedAt).inWholeSeconds <= query.staleAfterSeconds) {
                AppResult.Success(Unit)
            } else {
                fetchAndStore(key, filter, now)
            }
        } else {
            fetchAndStore(key, filter, now)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    private suspend fun fetchAndStore(key: String, filter: FeedFilter, now: kotlin.time.Instant): AppResult<Unit> {
        val dtos = remoteDataSource.matchFeed(filter)
        val entities = dtos.mapIndexed { index, dto -> dto.toEntity(key, index) }

        feedDao.deletePosts(key)
        feedDao.insertPosts(entities)
        feedDao.upsertQuery(
            FeedQueryEntity(
                queryKey = key,
                filterJson = key,
                fetchedAt = now,
                staleAfterSeconds = FEED_STALE_AFTER_SECONDS,
            )
        )
        feedDao.deleteQueriesOlderThan(now - 7.days)
        feedDao.deleteOrphanedPosts()

        return AppResult.Success(Unit)
    }

    override suspend fun getFeedPost(id: String): AppResult<FeedPost> = try {
        val remoteDto = remoteDataSource.getFeedPost(id)
        if (remoteDto != null) {
            AppResult.Success(remoteDto.toDomain())
        } else {
            AppResult.Error(AppError.NotFound)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        val appError = e.toAppError()
        if (appError is AppError.Offline) {
            val cached = feedDao.findAnyByPostId(id)
            if (cached != null) {
                AppResult.Success(cached.toDomain())
            } else {
                AppResult.Error(appError)
            }
        } else {
            AppResult.Error(appError)
        }
    }
}

/** Other members' posts can't be pushed by Realtime (owner-only rows), so the feed is re-fetched when older than this. */
private const val FEED_STALE_AFTER_SECONDS = 60L
