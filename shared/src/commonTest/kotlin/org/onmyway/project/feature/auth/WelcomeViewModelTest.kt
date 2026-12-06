package org.onmyway.project.feature.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.onmyway.project.core.auth.SignInOutcome
import org.onmyway.project.feature.auth.presentation.WelcomeUiEffect
import org.onmyway.project.feature.auth.presentation.WelcomeUiIntent
import org.onmyway.project.feature.auth.presentation.WelcomeViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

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
    fun googleClickSetsSigningInAndEmitsEffect() = runTest(testDispatcher) {
        val vm = WelcomeViewModel()

        vm.onIntent(WelcomeUiIntent.GoogleClicked)

        assertTrue(vm.uiState.value.isSigningIn)
        val effect = vm.effects.first()
        assertEquals(WelcomeUiEffect.StartGoogleSignIn, effect)
    }

    @Test
    fun cancelledClearsSigningIn() = runTest(testDispatcher) {
        val vm = WelcomeViewModel()
        vm.onIntent(WelcomeUiIntent.GoogleClicked)

        vm.onIntent(WelcomeUiIntent.SignInFinished(SignInOutcome.Cancelled))

        assertFalse(vm.uiState.value.isSigningIn)
    }

    @Test
    fun failedSetsErrorMessageAndClearsSigningIn() = runTest(testDispatcher) {
        val vm = WelcomeViewModel()
        vm.onIntent(WelcomeUiIntent.GoogleClicked)

        vm.onIntent(WelcomeUiIntent.SignInFinished(SignInOutcome.Failed("Error")))

        assertFalse(vm.uiState.value.isSigningIn)
        assertNotNull(vm.uiState.value.errorMessage)
        assertEquals("Couldn't sign in with Google. Please try again.", vm.uiState.value.errorMessage)
    }

    @Test
    fun resumeWhileAccountSheetClosesKeepsSpinnerUntilResult() = runTest(testDispatcher) {
        val vm = WelcomeViewModel()
        vm.onIntent(WelcomeUiIntent.GoogleClicked)
        vm.onIntent(WelcomeUiIntent.ScreenResumed)
        advanceTimeBy(2_000)
        assertTrue(vm.uiState.value.isSigningIn)

        vm.onIntent(WelcomeUiIntent.SignInFinished(SignInOutcome.Cancelled))
        advanceUntilIdle()
        assertFalse(vm.uiState.value.isSigningIn)
    }

    @Test
    fun spinnerClearsWhenNoResultEverArrives() = runTest(testDispatcher) {
        val vm = WelcomeViewModel()
        vm.onIntent(WelcomeUiIntent.GoogleClicked)
        vm.onIntent(WelcomeUiIntent.ScreenResumed)
        advanceTimeBy(WelcomeViewModel.STALE_SPINNER_MS + 1)
        assertFalse(vm.uiState.value.isSigningIn)
    }
}
