package org.onmyway.project.feature.account

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.RouteSummary
import org.onmyway.project.domain.repository.AccountRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.feature.account.presentation.DeleteAccountUiIntent
import org.onmyway.project.feature.account.presentation.DeleteAccountViewModel

private class FakeAccountRepo(var result: AppResult<Unit> = AppResult.Success(Unit)) : AccountRepository {
    var deleteCalls = 0
    var sessionEnded = false
    override suspend fun deleteAccount(): AppResult<Unit> {
        deleteCalls++
        return result
    }
    override suspend fun endSessionAfterDeletion() {
        sessionEnded = true
    }
}

private class FakeBookings(val list: List<Booking>) : BookingRepository {
    override fun observeMyBookings(): Flow<List<Booking>> = flowOf(list)
    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun cancel(bookingId: String): AppResult<Unit> = AppResult.Success(Unit)
}

private class FixedClock(val at: Instant) : Clock {
    override fun now(): Instant = at
}

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteAccountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val now = Instant.fromEpochMilliseconds(1_800_000_000_000L)

    @BeforeTest fun setUp() = Dispatchers.setMain(dispatcher)
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun booking(id: String, status: BookingStatus, name: String, updated: Instant, deleted: Boolean = false) = Booking(
        id = id, seatRequestId = "r$id", postId = "p$id", seats = 1, status = status, isHost = true,
        otherMember = OwnerSummary("u$id", name, null, false, deleted = deleted),
        route = RouteSummary(
            CommutePostType.RIDE_OFFER, "Bahria Phase 7", "Blue Area",
            CommuteSchedule(LocalTime(8, 0), LocalTime(8, 15), setOf(DayOfWeek.MONDAY), "Asia/Karachi"),
        ),
        vehicleMakeModel = null, vehicleColor = null, roomId = null, createdAt = updated, updatedAt = updated,
    )

    @Test
    fun warnsAboutActiveRidesAndThisWeeksRiders() = runTest(dispatcher) {
        val vm = DeleteAccountViewModel(
            FakeAccountRepo(),
            FakeBookings(listOf(
                booking("1", BookingStatus.CONFIRMED, "Hamza R.", now - 20.days),
                booking("2", BookingStatus.CANCELLED_BY_PASSENGER, "Sana M.", now - 2.days),
                booking("3", BookingStatus.CANCELLED_BY_PASSENGER, "Ali K.", now - 10.days),
                booking("4", BookingStatus.CONFIRMED, "Hamza R.", now - 1.days),
                booking("5", BookingStatus.CANCELLED_BY_HOST, "Deleted member", now - 1.days, deleted = true),
            )),
            FixedClock(now),
        )
        testScheduler.advanceUntilIdle()
        assertEquals(2, vm.uiState.value.activeRides)
        assertEquals(listOf("Hamza R.", "Sana M."), vm.uiState.value.recentRiders)
    }

    @Test
    fun needsTheConfirmWordBeforeDeleting() = runTest(dispatcher) {
        val repo = FakeAccountRepo()
        val vm = DeleteAccountViewModel(repo, FakeBookings(emptyList()), FixedClock(now))
        vm.onIntent(DeleteAccountUiIntent.ConfirmTextChanged("delet"))
        vm.onIntent(DeleteAccountUiIntent.DeleteClicked)
        testScheduler.advanceUntilIdle()
        assertEquals(0, repo.deleteCalls)

        vm.onIntent(DeleteAccountUiIntent.ConfirmTextChanged(" delete "))
        assertEquals(true, vm.uiState.value.canDelete)
    }

    @Test
    fun successShowsConfirmationThenEndsTheSession() = runTest(dispatcher) {
        val repo = FakeAccountRepo()
        val vm = DeleteAccountViewModel(repo, FakeBookings(emptyList()), FixedClock(now))
        vm.onIntent(DeleteAccountUiIntent.ConfirmTextChanged("DELETE"))
        vm.onIntent(DeleteAccountUiIntent.DeleteClicked)
        testScheduler.advanceUntilIdle()
        assertEquals(1, repo.deleteCalls)
        assertEquals(true, vm.uiState.value.done)
        assertEquals(false, repo.sessionEnded)

        vm.onIntent(DeleteAccountUiIntent.DeleteClicked) // no second call once done
        vm.onIntent(DeleteAccountUiIntent.DoneAcknowledged)
        testScheduler.advanceUntilIdle()
        assertEquals(1, repo.deleteCalls)
        assertEquals(true, repo.sessionEnded)
    }

    @Test
    fun offlineKeepsTheAccountAndAllowsRetry() = runTest(dispatcher) {
        val repo = FakeAccountRepo(AppResult.Error(AppError.Offline))
        val vm = DeleteAccountViewModel(repo, FakeBookings(emptyList()), FixedClock(now))
        vm.onIntent(DeleteAccountUiIntent.ConfirmTextChanged("DELETE"))
        vm.onIntent(DeleteAccountUiIntent.DeleteClicked)
        testScheduler.advanceUntilIdle()
        assertEquals("You're offline. Try again when you're connected.", vm.uiState.value.errorMessage)
        vm.onIntent(DeleteAccountUiIntent.ErrorDismissed)
        testScheduler.advanceUntilIdle()
        assertEquals(false, repo.sessionEnded)
        assertEquals(true, vm.uiState.value.canDelete)
    }

    @Test
    fun endedSessionSignsOutAfterTheMessage() = runTest(dispatcher) {
        val repo = FakeAccountRepo(AppResult.Error(AppError.Auth("account_deleted")))
        val vm = DeleteAccountViewModel(repo, FakeBookings(emptyList()), FixedClock(now))
        vm.onIntent(DeleteAccountUiIntent.ConfirmTextChanged("DELETE"))
        vm.onIntent(DeleteAccountUiIntent.DeleteClicked)
        testScheduler.advanceUntilIdle()
        assertEquals(true, vm.uiState.value.signOutOnDismiss)
        vm.onIntent(DeleteAccountUiIntent.ErrorDismissed)
        testScheduler.advanceUntilIdle()
        assertEquals(true, repo.sessionEnded)
    }
}
