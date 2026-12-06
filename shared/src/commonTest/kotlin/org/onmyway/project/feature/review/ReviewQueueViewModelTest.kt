package org.onmyway.project.feature.review

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.ReviewItem
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.repository.ReviewRepository
import org.onmyway.project.feature.review.presentation.ReviewQueueUiIntent
import org.onmyway.project.feature.review.presentation.ReviewQueueViewModel

private class FakeReviewRepo(
    private val reviewer: Boolean = true,
    var decideResult: AppResult<Unit> = AppResult.Success(Unit),
) : ReviewRepository {
    val decisions = mutableListOf<Triple<String, Boolean, String?>>()
    var approvedExpiry: LocalDate? = null
    var kind: VerificationKind = VerificationKind.CNIC
    override suspend fun isReviewer() = reviewer
    override suspend fun queue(): AppResult<List<ReviewItem>> = AppResult.Success(
        listOf(
            ReviewItem(
                id = "v1", userId = "u2", kind = kind,
                documentPaths = listOf("u2/cnic/a.jpg", "u2/cnic/b.jpg", "u2/cnic/c.jpg"),
                submittedAt = Instant.fromEpochSeconds(1_800_000_000), memberName = "Sana Malik",
                memberSince = Instant.fromEpochSeconds(1_799_000_000), cnicVerified = false,
                licenceVerified = false, vehicle = null,
            ),
        ),
    )
    override suspend fun documentUrl(path: String): AppResult<String> = AppResult.Success("https://signed/$path")
    override suspend fun approve(id: String, expiresOn: LocalDate?): AppResult<Unit> {
        decisions += Triple(id, true, null); approvedExpiry = expiresOn; return decideResult
    }
    override suspend fun reject(id: String, reason: String): AppResult<Unit> { decisions += Triple(id, false, reason); return decideResult }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewQueueViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() { Dispatchers.setMain(testDispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun nonReviewerSeesNothing() = runTest(testDispatcher) {
        val vm = ReviewQueueViewModel(FakeReviewRepo(reviewer = false))
        testScheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.notAllowed)
        assertTrue(vm.uiState.value.items.isEmpty())
    }

    @Test
    fun openShowsLabelledDocumentsWithLinks() = runTest(testDispatcher) {
        val vm = ReviewQueueViewModel(FakeReviewRepo())
        testScheduler.advanceUntilIdle()
        assertEquals(1, vm.uiState.value.items.size)

        vm.onIntent(ReviewQueueUiIntent.ItemClicked("v1"))
        testScheduler.advanceUntilIdle()
        val docs = vm.uiState.value.detail!!.documents
        assertEquals(listOf("CNIC front", "CNIC back", "Selfie holding CNIC"), docs.map { it.label })
        assertEquals("https://signed/u2/cnic/c.jpg", docs[2].url)
    }

    @Test
    fun rejectNeedsReasonThenRemovesItem() = runTest(testDispatcher) {
        val repo = FakeReviewRepo()
        val vm = ReviewQueueViewModel(repo)
        testScheduler.advanceUntilIdle()
        vm.onIntent(ReviewQueueUiIntent.ItemClicked("v1"))
        vm.onIntent(ReviewQueueUiIntent.RejectClicked)
        vm.onIntent(ReviewQueueUiIntent.ConfirmReject)
        testScheduler.advanceUntilIdle()
        assertTrue(repo.decisions.isEmpty())

        vm.onIntent(ReviewQueueUiIntent.ReasonChanged("Photo is blurry"))
        vm.onIntent(ReviewQueueUiIntent.ConfirmReject)
        testScheduler.advanceUntilIdle()
        assertEquals(Triple("v1", false, "Photo is blurry"), repo.decisions.single())
        assertNull(vm.uiState.value.detail)
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals("CNIC rejected", vm.uiState.value.dialog?.title)
    }

    @Test
    fun alreadyDecidedRemovesItem() = runTest(testDispatcher) {
        val repo = FakeReviewRepo(decideResult = AppResult.Error(AppError.Conflict("already_decided")))
        val vm = ReviewQueueViewModel(repo)
        testScheduler.advanceUntilIdle()
        vm.onIntent(ReviewQueueUiIntent.ItemClicked("v1"))
        vm.onIntent(ReviewQueueUiIntent.ApproveClicked)
        assertTrue(vm.uiState.value.confirmApprove)
        assertTrue(repo.decisions.isEmpty())
        vm.onIntent(ReviewQueueUiIntent.ConfirmApprove)
        testScheduler.advanceUntilIdle()
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals("Already decided by another reviewer.", vm.uiState.value.dialog?.message)
        assertEquals(false, vm.uiState.value.confirmApprove)
    }

    @Test
    fun licenceApprovalNeedsAFutureExpiryDate() = runTest(testDispatcher) {
        val repo = FakeReviewRepo().apply { kind = VerificationKind.LICENCE }
        val fixedNow = object : Clock { override fun now() = Instant.parse("2026-12-06T10:00:00Z") }
        val vm = ReviewQueueViewModel(repo, fixedNow)
        testScheduler.advanceUntilIdle()
        vm.onIntent(ReviewQueueUiIntent.ItemClicked("v1"))
        assertTrue(vm.uiState.value.detail!!.needsExpiry)

        vm.onIntent(ReviewQueueUiIntent.ApproveClicked)
        assertEquals("Expiry date needed", vm.uiState.value.dialog?.title)
        assertEquals(false, vm.uiState.value.confirmApprove)

        vm.onIntent(ReviewQueueUiIntent.DialogDismissed)
        vm.onIntent(ReviewQueueUiIntent.ExpiryChanged("05/12/2026"))   // yesterday
        vm.onIntent(ReviewQueueUiIntent.ApproveClicked)
        assertEquals(false, vm.uiState.value.confirmApprove)

        vm.onIntent(ReviewQueueUiIntent.DialogDismissed)
        vm.onIntent(ReviewQueueUiIntent.ExpiryChanged("12/03/2028"))
        vm.onIntent(ReviewQueueUiIntent.ApproveClicked)
        assertTrue(vm.uiState.value.confirmApprove)
        vm.onIntent(ReviewQueueUiIntent.ConfirmApprove)
        testScheduler.advanceUntilIdle()
        assertEquals(LocalDate(2028, 3, 12), repo.approvedExpiry)
    }
}
