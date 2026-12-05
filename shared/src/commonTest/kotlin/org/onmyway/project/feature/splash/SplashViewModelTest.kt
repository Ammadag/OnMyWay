package org.onmyway.project.feature.splash

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.feature.splash.presentation.SplashUiEffect
import org.onmyway.project.feature.splash.presentation.SplashViewModel

class FakeAuthRepository(
    initialState: SessionState = SessionState.Unknown,
) : AuthRepository {
    val _session = MutableStateFlow(initialState)
    override val session: Flow<SessionState> = _session

    override fun currentUserId(): String? =
        (_session.value as? SessionState.SignedIn)?.userId

    override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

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
    fun signedInEmitsNavigateToToday() = runTest(testDispatcher) {
        val authRepo = FakeAuthRepository(SessionState.SignedIn("user1"))
        val vm = SplashViewModel(authRepo)

        advanceTimeBy(601)
        val effect = vm.effects.first()
        assertEquals(SplashUiEffect.NavigateToToday, effect)
    }

    @Test
    fun signedOutEmitsNavigateToWelcome() = runTest(testDispatcher) {
        val authRepo = FakeAuthRepository(SessionState.SignedOut)
        val vm = SplashViewModel(authRepo)

        advanceTimeBy(601)
        val effect = vm.effects.first()
        assertEquals(SplashUiEffect.NavigateToWelcome, effect)
    }

    @Test
    fun staysUnknownEmitsNavigateToWelcomeAfter5Seconds() = runTest(testDispatcher) {
        val authRepo = FakeAuthRepository(SessionState.Unknown)
        val vm = SplashViewModel(authRepo)

        advanceTimeBy(5601)
        val effect = vm.effects.first()
        assertEquals(SplashUiEffect.NavigateToWelcome, effect)
    }
}
