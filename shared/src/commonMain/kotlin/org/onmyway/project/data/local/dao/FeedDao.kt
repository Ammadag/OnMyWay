package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant
import org.onmyway.project.data.local.entity.FeedPostEntity
import org.onmyway.project.data.local.entity.FeedQueryEntity

@Dao
interface FeedDao {
    @Query("SELECT * FROM feed_posts WHERE queryKey = :key ORDER BY position")
    fun observePosts(key: String): Flow<List<FeedPostEntity>>

    @Query("SELECT * FROM feed_queries WHERE queryKey = :key")
    fun observeQuery(key: String): Flow<FeedQueryEntity?>

    @Query("SELECT * FROM feed_posts WHERE postId = :postId ORDER BY rowid DESC LIMIT 1")
    suspend fun findAnyByPostId(postId: String): FeedPostEntity?

    @Query("DELETE FROM feed_posts WHERE queryKey = :key")
    suspend fun deletePosts(key: String)

    @Insert
    suspend fun insertPosts(posts: List<FeedPostEntity>)

    @Upsert
    suspend fun upsertQuery(query: FeedQueryEntity)

    @Query("DELETE FROM feed_queries WHERE fetchedAt < :before")
    suspend fun deleteQueriesOlderThan(before: Instant)

    @Query("DELETE FROM feed_posts WHERE queryKey NOT IN (SELECT queryKey FROM feed_queries)")
    suspend fun deleteOrphanedPosts()

    @Query("DELETE FROM feed_posts")
    suspend fun deleteAllPosts()

    @Query("DELETE FROM feed_queries")
    suspend fun deleteAllQueries()
}
