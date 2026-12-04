package org.onmyway.project.data.local.dao

import androidx.room.Embedded
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity
import org.onmyway.project.domain.model.SyncStatus

data class MyCommutePostWithDetails(
    @Embedded val post: MyCommutePostEntity,
    @Relation(parentColumn = "id", entityColumn = "postId") val offer: MyRideOfferDetailsEntity?,
    @Relation(parentColumn = "id", entityColumn = "postId") val request: MyRideRequestDetailsEntity?,
)

@Dao
interface MyCommutePostDao {
    @Transaction
    @Query("SELECT * FROM my_commute_posts WHERE deletedAt IS NULL ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MyCommutePostWithDetails>>

    @Transaction
    @Query("SELECT * FROM my_commute_posts WHERE id = :id")
    fun observeById(id: String): Flow<MyCommutePostWithDetails?>

    @Upsert
    suspend fun upsertPost(post: MyCommutePostEntity)

    @Upsert
    suspend fun upsertOffer(offer: MyRideOfferDetailsEntity)

    @Upsert
    suspend fun upsertRequest(request: MyRideRequestDetailsEntity)

    @Query("DELETE FROM my_ride_offer_details WHERE postId = :postId")
    suspend fun deleteOffer(postId: String)

    @Query("DELETE FROM my_ride_request_details WHERE postId = :postId")
    suspend fun deleteRequest(postId: String)

    @Query("UPDATE my_commute_posts SET syncStatus = :status, lastSyncedAt = :at, version = :version WHERE id = :id")
    suspend fun markSynced(id: String, status: SyncStatus, at: Instant, version: Long)

    @Query("DELETE FROM my_commute_posts WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM my_ride_offer_details")
    suspend fun deleteAllOffers()

    @Query("DELETE FROM my_ride_request_details")
    suspend fun deleteAllRequests()

    @Query("DELETE FROM my_commute_posts")
    suspend fun deleteAllPosts()
}
