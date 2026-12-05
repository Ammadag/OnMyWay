package org.onmyway.project.feature.find_ride

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.AreaKind
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.model.FeedPost
import org.onmyway.project.domain.model.FeedSnapshot
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.MatchingRepository
import org.onmyway.project.domain.service.LocationProvider
import org.onmyway.project.feature.find_ride.presentation.FindRideUiIntent
import org.onmyway.project.feature.find_ride.presentation.FindRideViewModel
import org.onmyway.project.feature.find_ride.presentation.FindTarget

private class FakeAreaRepo(val areas: List<Area>) : AreaRepository {
    override fun observeAreas(): Flow<List<Area>> = flowOf(areas)
    override suspend fun refreshAreas(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun nearestArea(point: GeoPoint, maxMeters: Int): Area? = areas.firstOrNull()
}

private class FakeMatchingRepo : MatchingRepository {
    override fun observeFeed(filter: FeedFilter): Flow<FeedSnapshot> = flowOf(FeedSnapshot(posts = emptyList(), isStale = false, fetchedAt = null))
    override suspend fun refreshFeed(filter: FeedFilter, force: Boolean): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun getFeedPost(id: String): AppResult<FeedPost> = AppResult.Error(AppError.NotFound)
}

private class FakeCommutePostRepo : CommutePostRepository {
    override fun observeMyPosts(): Flow<List<CommutePost>> = flowOf(emptyList())
    override fun observeMyPost(id: String): Flow<CommutePost?> = flowOf(null)
    override suspend fun createPost(draft: CommutePostDraft): AppResult<String> = AppResult.Success("id")
    override suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun deletePost(id: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun refreshMyPosts(): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeLocationProvider : LocationProvider {
    override suspend fun currentLocation(): AppResult<GeoPoint> = AppResult.Success(GeoPoint(33.5, 73.1))
}

@OptIn(ExperimentalCoroutinesApi::class)
class FindRideViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val area1 = Area("a1", "Jinnah Garden", "Islamabad", GeoPoint(33.5, 73.1), AreaKind.NEIGHBOURHOOD)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pickingAreaUpdatesState() = runTest(testDispatcher) {
        val areaRepo = FakeAreaRepo(listOf(area1))
        val matchingRepo = FakeMatchingRepo()
        val postRepo = FakeCommutePostRepo()
        val locProvider = FakeLocationProvider()
        val vm = FindRideViewModel(areaRepo, matchingRepo, postRepo, locProvider)

        testScheduler.advanceUntilIdle()

        vm.onIntent(FindRideUiIntent.PickerOpened(FindTarget.From))
        vm.onIntent(FindRideUiIntent.AreaPicked("a1"))

        assertEquals("Jinnah Garden", vm.uiState.value.from?.name)
    }
}
