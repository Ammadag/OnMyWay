package org.onmyway.project.feature.create_post

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.GeoPoint
import org.onmyway.project.domain.model.Area
import org.onmyway.project.domain.model.AreaKind
import org.onmyway.project.domain.model.CommutePost
import org.onmyway.project.domain.model.CommutePostDraft
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.repository.AreaRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.service.LocationProvider
import org.onmyway.project.feature.create_post.presentation.AreaPickerTarget
import org.onmyway.project.feature.create_post.presentation.CreatePostUiIntent
import org.onmyway.project.feature.create_post.presentation.CreatePostViewModel
import org.onmyway.project.feature.create_post.presentation.PostKind

private class FakeAreaRepository(val areaList: List<Area>) : AreaRepository {
    override fun observeAreas(): Flow<List<Area>> = flowOf(areaList)
    override suspend fun refreshAreas(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun nearestArea(point: GeoPoint, maxMeters: Int): Area? = areaList.firstOrNull()
}

private class FakeCommutePostRepository : CommutePostRepository {
    var lastCreatedDraft: CommutePostDraft? = null

    override fun observeMyPosts(): Flow<List<CommutePost>> = flowOf(emptyList())
    override fun observeMyPost(id: String): Flow<CommutePost?> = flowOf(null)

    override suspend fun createPost(draft: CommutePostDraft): AppResult<String> {
        lastCreatedDraft = draft
        return AppResult.Success("post-123")
    }

    override suspend fun updatePost(id: String, draft: CommutePostDraft): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun setStatus(id: String, status: CommutePostStatus): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun deletePost(id: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun refreshMyPosts(): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeLocationProvider : LocationProvider {
    override suspend fun currentLocation(): AppResult<GeoPoint> = AppResult.Success(GeoPoint(33.5, 73.1))
}

@OptIn(ExperimentalCoroutinesApi::class)
class CreatePostViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val area1 = Area("a1", "Jinnah Garden", "Islamabad", GeoPoint(33.5, 73.1), AreaKind.NEIGHBOURHOOD)
    private val area2 = Area("a2", "Blue Area", "Islamabad", GeoPoint(33.7, 73.0), AreaKind.OFFICE_HUB)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun publishValidationDetectsMissingFields() = runTest(testDispatcher) {
        val areaRepo = FakeAreaRepository(listOf(area1, area2))
        val postRepo = FakeCommutePostRepository()
        val locProvider = FakeLocationProvider()
        val vm = CreatePostViewModel(areaRepo, postRepo, locProvider)
        testScheduler.advanceUntilIdle()

        vm.onIntent(CreatePostUiIntent.PublishClicked)

        val errors = vm.uiState.value.errors
        assertNotNull(errors["pickup"])
        assertNotNull(errors["dropOff"])
        assertNotNull(errors["departFrom"])
    }

    @Test
    fun samePickupAndDropOffError() = runTest(testDispatcher) {
        val areaRepo = FakeAreaRepository(listOf(area1, area2))
        val postRepo = FakeCommutePostRepository()
        val locProvider = FakeLocationProvider()
        val vm = CreatePostViewModel(areaRepo, postRepo, locProvider)
        testScheduler.advanceUntilIdle()

        vm.onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.Pickup))
        vm.onIntent(CreatePostUiIntent.AreaPicked("a1"))
        vm.onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.DropOff))
        vm.onIntent(CreatePostUiIntent.AreaPicked("a1"))
        vm.onIntent(CreatePostUiIntent.TimeChipClicked(org.onmyway.project.feature.create_post.presentation.TimeTarget.From))
        vm.onIntent(CreatePostUiIntent.TimePicked(LocalTime(8, 0)))

        vm.onIntent(CreatePostUiIntent.PublishClicked)

        val errors = vm.uiState.value.errors
        assertEquals("Pickup and drop-off must be different", errors["sameArea"])
    }

    @Test
    fun validFormCreatesPost() = runTest(testDispatcher) {
        val areaRepo = FakeAreaRepository(listOf(area1, area2))
        val postRepo = FakeCommutePostRepository()
        val locProvider = FakeLocationProvider()
        val vm = CreatePostViewModel(areaRepo, postRepo, locProvider)
        testScheduler.advanceUntilIdle()

        vm.onIntent(CreatePostUiIntent.KindSelected(PostKind.Offer))
        vm.onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.Pickup))
        vm.onIntent(CreatePostUiIntent.AreaPicked("a1"))
        vm.onIntent(CreatePostUiIntent.AreaPickerOpened(AreaPickerTarget.DropOff))
        vm.onIntent(CreatePostUiIntent.AreaPicked("a2"))
        vm.onIntent(CreatePostUiIntent.TimeChipClicked(org.onmyway.project.feature.create_post.presentation.TimeTarget.From))
        vm.onIntent(CreatePostUiIntent.TimePicked(LocalTime(8, 0)))

        vm.onIntent(CreatePostUiIntent.PublishClicked)
        testScheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.errors.isEmpty())
        assertNotNull(postRepo.lastCreatedDraft)
        assertEquals("Jinnah Garden", postRepo.lastCreatedDraft?.pickup?.title)
        assertEquals("Blue Area", postRepo.lastCreatedDraft?.dropOff?.title)
    }
}
