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
import org.onmyway.project.domain.model.CommutePostStatus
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

    @Transaction
    @Query("SELECT * FROM my_commute_posts WHERE id = :id")
    suspend fun getById(id: String): MyCommutePostWithDetails?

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

    @Query("UPDATE my_commute_posts SET version = :version WHERE id = :id")
    suspend fun updateVersion(id: String, version: Long)

    @Query("UPDATE my_ride_offer_details SET availableSeats = :availableSeats WHERE postId = :postId")
    suspend fun updateAvailableSeats(postId: String, availableSeats: Int)

    @Query("UPDATE my_commute_posts SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: SyncStatus)

    @Query("UPDATE my_commute_posts SET status = :status, syncStatus = :syncStatus, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePostStatus(id: String, status: CommutePostStatus, syncStatus: SyncStatus, updatedAt: Instant)

    @Query("UPDATE my_commute_posts SET deletedAt = :deletedAt, syncStatus = :syncStatus WHERE id = :id")
    suspend fun markDeleted(id: String, deletedAt: Instant, syncStatus: SyncStatus)

    @Query("DELETE FROM my_commute_posts WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM my_commute_posts WHERE syncStatus = 'SYNCED' AND id NOT IN (:ids)")
    suspend fun deleteSyncedNotIn(ids: List<String>)

    @Query("DELETE FROM my_commute_posts WHERE syncStatus = 'SYNCED'")
    suspend fun deleteAllSynced()

    @Query("DELETE FROM my_ride_offer_details")
    suspend fun deleteAllOffers()

    @Query("DELETE FROM my_ride_request_details")
    suspend fun deleteAllRequests()

    @Query("DELETE FROM my_commute_posts")
    suspend fun deleteAllPosts()
}
