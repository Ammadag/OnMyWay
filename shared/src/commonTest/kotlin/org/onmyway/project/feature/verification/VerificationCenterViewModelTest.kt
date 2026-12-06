package org.onmyway.project.feature.verification

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.designsystem.components.VerificationRowStatus
import org.onmyway.project.domain.model.Profile
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.model.Vehicle
import org.onmyway.project.domain.model.VehicleDraft
import org.onmyway.project.domain.model.Verification
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.feature.verification.presentation.VerificationCenterUiIntent
import org.onmyway.project.feature.verification.presentation.VerificationCenterViewModel

private class FakeAuthRepo : AuthRepository {
    override val session = flowOf(SessionState.SignedIn("u1"))
    override fun currentUserId(): String = "u1"
    override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeProfileRepo : ProfileRepository {
    override fun observeProfile(userId: String) = flowOf(
        Profile("u1", "Ali", null, null, null, true, VerificationStatus.APPROVED, true, true)
    )
    override suspend fun refreshProfile(userId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun updateMyProfile(displayName: String, bio: String?): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeVerificationRepo : VerificationRepository {
    private val _verifications = MutableStateFlow<List<Verification>>(emptyList())
    override val verifications: StateFlow<List<Verification>> = _verifications

    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    override val vehicles: StateFlow<List<Vehicle>> = _vehicles

    var uploadedDocs = mutableListOf<ByteArray>()
    var submittedKind: VerificationKind? = null

    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun uploadDocument(kind: VerificationKind, image: ByteArray): AppResult<String> {
        uploadedDocs.add(image)
        return AppResult.Success("path/${uploadedDocs.size}.jpg")
    }

    override suspend fun submit(kind: VerificationKind, documentPaths: List<String>, vehicleId: String?): AppResult<Unit> {
        submittedKind = kind
        _verifications.value = _verifications.value + Verification("v1", kind, vehicleId, VerificationStatus.SUBMITTED, documentPaths.size)
        return AppResult.Success(Unit)
    }

    override suspend fun saveVehicle(vehicle: VehicleDraft): AppResult<String> = AppResult.Success("veh-1")
}

@OptIn(ExperimentalCoroutinesApi::class)
class VerificationCenterViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cnicSubmitFlowUploadsAndSubmits() = runTest(testDispatcher) {
        val verificationRepo = FakeVerificationRepo()
        val profileRepo = FakeProfileRepo()
        val authRepo = FakeAuthRepo()

        val vm = VerificationCenterViewModel(verificationRepo, profileRepo, authRepo)
        testScheduler.advanceUntilIdle()

        val bytes1 = byteArrayOf(1)
        val bytes2 = byteArrayOf(2)
        val bytes3 = byteArrayOf(3)

        vm.onIntent(VerificationCenterUiIntent.SubmitCnic(bytes1, bytes2, bytes3))
        testScheduler.advanceUntilIdle()

        assertEquals(3, verificationRepo.uploadedDocs.size)
        assertEquals(VerificationKind.CNIC, verificationRepo.submittedKind)
        assertEquals(VerificationRowStatus.InReview, vm.uiState.value.cnicStatus)
    }
}
