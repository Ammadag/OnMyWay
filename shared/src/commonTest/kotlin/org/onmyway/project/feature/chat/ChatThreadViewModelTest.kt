package org.onmyway.project.feature.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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
import kotlin.time.Instant
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.ChatMessage
import org.onmyway.project.domain.model.ChatRoom
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.SeatRequest
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.model.ReportReason
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.SafetyRepository
import org.onmyway.project.domain.repository.SeatRequestRepository
import org.onmyway.project.domain.service.PushTokenProvider
import org.onmyway.project.feature.chat.presentation.ChatThreadUiIntent
import org.onmyway.project.feature.chat.presentation.ChatThreadViewModel

private class FakeAuthRepo : AuthRepository {
    override val session = flowOf(SessionState.SignedIn("u1"))
    override fun currentUserId(): String = "u1"
    override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeSeatRequestRepo : SeatRequestRepository {
    override fun observeIncoming(): Flow<List<SeatRequest>> = flowOf(emptyList())
    override fun observeOutgoing(): Flow<List<SeatRequest>> = flowOf(emptyList())
    override fun observeMyRequestFor(postId: String): Flow<SeatRequest?> = flowOf(null)
    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun requestSeat(postId: String, seats: Int, message: String?): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun approve(requestId: String): AppResult<String> = AppResult.Success("room-1")
    override suspend fun reject(requestId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun cancel(requestId: String): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeBookingRepo : BookingRepository {
    override fun observeMyBookings(): Flow<List<Booking>> = flowOf(emptyList())
    override suspend fun refresh(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun cancel(bookingId: String): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakeSafetyRepo : SafetyRepository {
    override suspend fun reportUser(reportedUserId: String, postId: String?, messageId: String?, reason: ReportReason, details: String?): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun blockUser(blockedUserId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun reportLostItem(bookingId: String, details: String): AppResult<Unit> = AppResult.Success(Unit)
}

private class FakePushTokenProvider : PushTokenProvider {
    override val platform: String = "test"
    override suspend fun currentToken(): String? = null
    override fun clearNotification(tag: String) {}
}

private class FakeChatRepo(val now: Instant) : ChatRepository {
    var sentMessageText: String? = null

    val room = ChatRoom(
        id = "room-1",
        postId = "post-1",
        otherUser = OwnerSummary("u2", "Ali S.", null, true),
        routeTitle = "Jinnah Garden → Blue Area",
        lastMessagePreview = "Hello",
        lastMessageFromMe = false,
        lastMessageAt = now,
        myLastReadAt = now,
        otherLastReadAt = now,
        unreadCount = 0,
        createdAt = now,
    )

    override fun observeRooms(): Flow<List<ChatRoom>> = flowOf(listOf(room))
    override fun observeRoom(roomId: String): Flow<ChatRoom?> = flowOf(room)
    override fun observeMessages(roomId: String): Flow<List<ChatMessage>> = flowOf(
        listOf(
            ChatMessage("m1", "room-1", "u2", "Hey there!", now, SyncStatus.SYNCED)
        )
    )
    override fun observeUnreadTotal(): Flow<Int> = flowOf(0)
    override suspend fun refreshRooms(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun refreshMessages(roomId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun loadOlder(roomId: String): AppResult<Boolean> = AppResult.Success(false)
    override suspend fun sendMessage(roomId: String, body: String): AppResult<String> {
        sentMessageText = body
        return AppResult.Success("m2")
    }
    override suspend fun retryMessage(messageId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun markRead(roomId: String): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun openRoomForPost(postId: String): AppResult<String> = AppResult.Success("room-1")
    override suspend fun openRoomForRequest(requestId: String): AppResult<String> = AppResult.Success("room-1")
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatThreadViewModelTest {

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
    fun sendsMessageAndClearsDraft() = runTest(testDispatcher) {
        val chatRepo = FakeChatRepo(now)
        val bookingRepo = FakeBookingRepo()
        val seatReqRepo = FakeSeatRequestRepo()
        val safetyRepo = FakeSafetyRepo()
        val authRepo = FakeAuthRepo()
        val pushProvider = FakePushTokenProvider()
        val vm = ChatThreadViewModel("room-1", chatRepo, bookingRepo, seatReqRepo, safetyRepo, authRepo, pushProvider)

        testScheduler.advanceUntilIdle()

        assertEquals("Ali S.", vm.uiState.value.header?.name)
        assertEquals(3, vm.uiState.value.items.size)

        vm.onIntent(ChatThreadUiIntent.DraftChanged("See you at 8!"))
        vm.onIntent(ChatThreadUiIntent.SendClicked)

        testScheduler.advanceUntilIdle()

        assertEquals("See you at 8!", chatRepo.sentMessageText)
        assertEquals("", vm.uiState.value.draft)
    }
}
