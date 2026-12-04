package org.onmyway.project.data.sync

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.MyCommutePostWithDetails
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.SyncOutboxEntity
import org.onmyway.project.data.remote.CommutePostRemoteDataSource
import org.onmyway.project.data.remote.MyPostDto
import org.onmyway.project.data.remote.UpsertResult
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus

private class FakeMyCommutePostDao : MyCommutePostDao {
    val posts = mutableMapOf<String, MyCommutePostEntity>()
    val offers = mutableMapOf<String, MyRideOfferDetailsEntity>()

    override fun observeAll(): Flow<List<MyCommutePostWithDetails>> = flowOf(emptyList())
    override fun observeById(id: String): Flow<MyCommutePostWithDetails?> = flowOf(getByIdSync(id))

    private fun getByIdSync(id: String): MyCommutePostWithDetails? {
        val p = posts[id] ?: return null
        return MyCommutePostWithDetails(p, offers[id], null)
    }

    override suspend fun getById(id: String): MyCommutePostWithDetails? = getByIdSync(id)

    override suspend fun upsertPost(post: MyCommutePostEntity) { posts[post.id] = post }
    override suspend fun upsertOffer(offer: MyRideOfferDetailsEntity) { offers[offer.postId] = offer }
    override suspend fun upsertRequest(request: org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity) {}
    override suspend fun deleteOffer(postId: String) { offers.remove(postId) }
    override suspend fun deleteRequest(postId: String) {}

    override suspend fun markSynced(id: String, status: SyncStatus, at: Instant, version: Long) {
        posts[id]?.let {
            posts[id] = it.copy(syncStatus = status, lastSyncedAt = at, version = version)
        }
    }

    override suspend fun updateVersion(id: String, version: Long) {
        posts[id]?.let { posts[id] = it.copy(version = version) }
    }

    override suspend fun updateAvailableSeats(postId: String, availableSeats: Int) {
        offers[postId]?.let { offers[postId] = it.copy(availableSeats = availableSeats) }
    }

    override suspend fun updateSyncStatus(id: String, status: SyncStatus) {
        posts[id]?.let { posts[id] = it.copy(syncStatus = status) }
    }

    override suspend fun updatePostStatus(id: String, status: CommutePostStatus, syncStatus: SyncStatus, updatedAt: Instant) {
        posts[id]?.let { posts[id] = it.copy(status = status, syncStatus = syncStatus, updatedAt = updatedAt) }
    }

    override suspend fun markDeleted(id: String, deletedAt: Instant, syncStatus: SyncStatus) {
        posts[id]?.let { posts[id] = it.copy(deletedAt = deletedAt, syncStatus = syncStatus) }
    }

    override suspend fun hardDelete(id: String) {
        posts.remove(id)
        offers.remove(id)
    }

    override suspend fun deleteSyncedNotIn(ids: List<String>) {}
    override suspend fun deleteAllSynced() {}
    override suspend fun deleteAllOffers() { offers.clear() }
    override suspend fun deleteAllRequests() {}
    override suspend fun deleteAllPosts() { posts.clear(); offers.clear() }
}

private class FakeCommutePostRemote : CommutePostRemoteDataSource {
    var lastExpectedVersionPassed: Long? = null
    var upsertResultToReturn = UpsertResult(1L, 3)
    var exceptionToThrow: Throwable? = null

    override suspend fun upsert(post: JsonObject, expectedVersion: Long?): UpsertResult {
        exceptionToThrow?.let { throw it }
        lastExpectedVersionPassed = expectedVersion
        return upsertResultToReturn
    }

    override suspend fun delete(postId: String) {
        exceptionToThrow?.let { throw it }
    }

    override suspend fun fetchMine(): List<MyPostDto> = emptyList()
}

class CommutePostExecutorTest {

    private val now = Instant.fromEpochMilliseconds(1000000L)
    private val clock = object : Clock { override fun now(): Instant = now }

    @Test
    fun createSendsNullExpectedVersionAndUpdatesVersion() = runTest {
        val dao = FakeMyCommutePostDao()
        val remote = FakeCommutePostRemote()
        val executor = CommutePostExecutor(dao, remote, clock)

        val post = MyCommutePostEntity(
            id = "p1", ownerId = "u1", postType = CommutePostType.RIDE_OFFER,
            pickupTitle = "A", pickupLat = 0.0, pickupLng = 0.0,
            dropOffTitle = "B", dropOffLat = 0.0, dropOffLng = 0.0,
            departureFrom = LocalTime(8, 0), departureTo = LocalTime(8, 15),
            commuteDays = setOf(DayOfWeek.MONDAY), timeZoneId = "Asia/Karachi",
            note = null, visibility = PostVisibility.PUBLIC, status = CommutePostStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING, version = 0L, createdAt = now, updatedAt = now,
            lastSyncedAt = null, deletedAt = null,
        )
        val offer = MyRideOfferDetailsEntity("p1", null, 3, 3, 300L, 500, 500, true, false)
        dao.upsertPost(post)
        dao.upsertOffer(offer)

        val outboxItem = SyncOutboxEntity("o1", OutboxOperation.CREATE, SyncEntityType.COMMUTE_POST, "p1", "{}", OutboxStatus.PENDING, 0, null, now, now, now)

        val result = executor.execute(outboxItem)
        assertTrue(result is ExecutionResult.Success)
        assertNull(remote.lastExpectedVersionPassed)

        executor.onResult(outboxItem, result, stillHasPendingWork = false)
        assertEquals(SyncStatus.SYNCED, dao.posts["p1"]?.syncStatus)
        assertEquals(1L, dao.posts["p1"]?.version)
    }

    @Test
    fun updateSendsStoredVersion() = runTest {
        val dao = FakeMyCommutePostDao()
        val remote = FakeCommutePostRemote()
        val executor = CommutePostExecutor(dao, remote, clock)

        val post = MyCommutePostEntity(
            id = "p1", ownerId = "u1", postType = CommutePostType.RIDE_OFFER,
            pickupTitle = "A", pickupLat = 0.0, pickupLng = 0.0,
            dropOffTitle = "B", dropOffLat = 0.0, dropOffLng = 0.0,
            departureFrom = LocalTime(8, 0), departureTo = LocalTime(8, 15),
            commuteDays = setOf(DayOfWeek.MONDAY), timeZoneId = "Asia/Karachi",
            note = null, visibility = PostVisibility.PUBLIC, status = CommutePostStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING, version = 5L, createdAt = now, updatedAt = now,
            lastSyncedAt = null, deletedAt = null,
        )
        dao.upsertPost(post)

        val outboxItem = SyncOutboxEntity("o2", OutboxOperation.UPDATE, SyncEntityType.COMMUTE_POST, "p1", "{}", OutboxStatus.PENDING, 0, null, now, now, now)

        val result = executor.execute(outboxItem)
        assertTrue(result is ExecutionResult.Success)
        assertEquals(5L, remote.lastExpectedVersionPassed)
    }

    @Test
    fun deleteHardDeletesOnSuccess() = runTest {
        val dao = FakeMyCommutePostDao()
        val remote = FakeCommutePostRemote()
        val executor = CommutePostExecutor(dao, remote, clock)

        val post = MyCommutePostEntity(
            id = "p1", ownerId = "u1", postType = CommutePostType.RIDE_OFFER,
            pickupTitle = "A", pickupLat = 0.0, pickupLng = 0.0,
            dropOffTitle = "B", dropOffLat = 0.0, dropOffLng = 0.0,
            departureFrom = LocalTime(8, 0), departureTo = LocalTime(8, 15),
            commuteDays = setOf(DayOfWeek.MONDAY), timeZoneId = "Asia/Karachi",
            note = null, visibility = PostVisibility.PUBLIC, status = CommutePostStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING, version = 1L, createdAt = now, updatedAt = now,
            lastSyncedAt = null, deletedAt = now,
        )
        dao.upsertPost(post)

        val outboxItem = SyncOutboxEntity("o3", OutboxOperation.DELETE, SyncEntityType.COMMUTE_POST, "p1", "{}", OutboxStatus.PENDING, 0, null, now, now, now)

        val result = executor.execute(outboxItem)
        assertTrue(result is ExecutionResult.Success)

        executor.onResult(outboxItem, result, stillHasPendingWork = false)
        assertNull(dao.posts["p1"])
    }
}
