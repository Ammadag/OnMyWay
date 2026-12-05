package org.onmyway.project.feature.my_rides

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDetails
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.Place
import org.onmyway.project.domain.model.PostVisibility
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SyncRepository
import org.onmyway.project.feature.my_rides.presentation.MyRidesViewModel
import org.onmyway.project.feature.my_rides.presentation.PostSyncUi
import org.onmyway.project.feature.my_rides.presentation.formatDaysLine

private class FakeCommutePostRepo(val initialPosts: List<CommutePost>) : CommutePostRepository {
    override fun observeMyPosts(): Flow<List<CommutePost>> = flowOf(initialPosts)
    override fun observeMyPost(id: String): Flow<CommutePost?> = flowOf(initialPosts.firstOrNull { it.id == id })
    override suspend fun createPost(draft: CommutePostDraft): AppResult<String> = AppResult.Success("id")
    override suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun deletePost(id: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun refreshMyPosts(): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeSyncRepo : SyncRepository {
    override val pendingCount: Flow<Int> = flowOf(0)
    override suspend fun processOutbox(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun retryFailed(entityId: String): AppResult<Unit> = AppResult.Success(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class MyRidesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val now = Instant.fromEpochMilliseconds(1000000L)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun formatDaysLineCases() {
        assertEquals("Mon–Fri", formatDaysLine(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)))
        assertEquals("Every day", formatDaysLine(DayOfWeek.entries.toSet()))
        assertEquals("Weekends", formatDaysLine(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)))
        assertEquals("Mon, Wed, Fri", formatDaysLine(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)))
    }

    @Test
    fun mapsPostsAndSyncState() = runTest(testDispatcher) {
        val post = CommutePost(
            id = "p1",
            ownerId = "u1",
            type = CommutePostType.RIDE_OFFER,
            pickup = Place("Jinnah Garden", GeoPoint(33.5, 73.1)),
            dropOff = Place("Blue Area", GeoPoint(33.7, 73.0)),
            schedule = CommuteSchedule(LocalTime(8, 0), LocalTime(8, 15), setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), "Asia/Karachi"),
            note = null,
            visibility = PostVisibility.PUBLIC,
            status = CommutePostStatus.ACTIVE,
            details = CommutePostDetails.Offer(null, 3, 2, 300L, 500, 500, true, false),
            syncStatus = SyncStatus.PENDING,
            createdAt = now,
            updatedAt = now,
        )

        val postRepo = FakeCommutePostRepo(listOf(post))
        val syncRepo = FakeSyncRepo()
        val vm = MyRidesViewModel(postRepo, syncRepo)

        testScheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.myPosts.size)
        val uiPost = state.myPosts[0]
        assertEquals("Jinnah Garden → Blue Area", uiPost.title)
        assertEquals("Mon–Fri · 8:00 AM–8:15 AM", uiPost.scheduleLine)
        assertEquals("2 of 3 seats open", uiPost.detailLine)
        assertEquals(PostSyncUi.Pending, uiPost.sync)
    }
}
