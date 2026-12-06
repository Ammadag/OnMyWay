package org.onmyway.project.feature.verification

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import org.onmyway.project.domain.repository.PhoneRepository
import org.onmyway.project.feature.verification.presentation.phone.PhoneVerifyStep
import org.onmyway.project.feature.verification.presentation.phone.PhoneVerifyUiIntent
import org.onmyway.project.feature.verification.presentation.phone.PhoneVerifyViewModel

private class FakePhoneRepo : PhoneRepository {
    var requestedPhone: String? = null
    var verifiedCode: String? = null

    override suspend fun requestCode(e164Phone: String): AppResult<Unit> {
        requestedPhone = e164Phone
        return AppResult.Success(Unit)
    }

    override suspend fun verifyCode(e164Phone: String, code: String): AppResult<Unit> {
        verifiedCode = code
        return AppResult.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PhoneVerifyViewModelTest {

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
    fun validatesPhoneAndRequestsCode() = runTest(testDispatcher) {
        val phoneRepo = FakePhoneRepo()
        val vm = PhoneVerifyViewModel(phoneRepo)

        // Invalid phone
        vm.onIntent(PhoneVerifyUiIntent.PhoneInputChanged("123"))
        vm.onIntent(PhoneVerifyUiIntent.RequestCodeClicked)
        testScheduler.advanceUntilIdle()

        assertEquals("Enter a valid 10-digit number starting with 3 (e.g. 3001234567)", vm.uiState.value.errorMessage)

        // Valid phone
        vm.onIntent(PhoneVerifyUiIntent.PhoneInputChanged("3001234567"))
        vm.onIntent(PhoneVerifyUiIntent.RequestCodeClicked)
        testScheduler.advanceUntilIdle()

        assertEquals("+923001234567", phoneRepo.requestedPhone)
        assertEquals(PhoneVerifyStep.EnterOtp, vm.uiState.value.step)
    }
}
