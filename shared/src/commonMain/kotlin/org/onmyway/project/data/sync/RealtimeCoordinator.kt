package org.onmyway.project.data.sync

import co.touchlab.kermit.Logger
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Duration.Companion.milliseconds
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.domain.model.SessionState
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.BookingRepository
import org.onmyway.project.domain.repository.ChatRepository
import org.onmyway.project.domain.repository.CommutePostRepository
import org.onmyway.project.domain.repository.SeatRequestRepository

@OptIn(FlowPreview::class)
class RealtimeCoordinator(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository,
    private val seatRequestRepository: SeatRequestRepository,
    private val bookingRepository: BookingRepository,
    private val commutePostRepository: CommutePostRepository,
    private val networkMonitor: NetworkMonitor,
    private val scope: CoroutineScope,
) {
    private var job: Job? = null

    fun start() {
        if (job != null) return
        job = scope.launch {
            authRepository.session.collectLatest { session ->
                when (session) {
                    is SessionState.SignedIn -> {
                        val userId = session.userId
                        runCatching {
                            chatRepository.refreshRooms()
                            seatRequestRepository.refresh()
                            bookingRepository.refresh()
                            commutePostRepository.refreshMyPosts()
                        }

                        val channelName = "omw-user-$userId"
                        val channel = supabase.channel(channelName)

                        val chatFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") { table = "chat_messages" }
                        val membersFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") { table = "chat_room_members" }
                        val requestsFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") { table = "seat_requests" }
                        val bookingsFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") { table = "bookings" }

                        try {
                            channel.subscribe()
                            // Visible in Logcat / Xcode console (tag "Realtime"): SUBSCRIBED means live updates work.
                            val statusJob = launch {
                                channel.status.collect { Logger.withTag("Realtime").i { "channel status: $it" } }
                            }

                            val pendingChatRooms = MutableStateFlow<Set<String>>(emptySet())

                            val chatCollectJob = launch {
                                chatFlow.onEach { logEvent("chat_messages", it) }.collect { action ->
                                    val roomId = (action as? PostgresAction.Insert)?.record?.get("room_id")?.jsonPrimitive?.content
                                    if (roomId != null) {
                                        pendingChatRooms.update { it + roomId }
                                    } else {
                                        // dummy string just to trigger rooms refresh
                                        pendingChatRooms.update { it + "" }
                                    }
                                }
                            }

                            val chatRefreshJob = launch {
                                pendingChatRooms.filter { it.isNotEmpty() }.debounce(500.milliseconds).collect {
                                    val rooms = pendingChatRooms.getAndUpdate { emptySet() }
                                    runCatching {
                                        chatRepository.refreshRooms()
                                        rooms.filter { it.isNotEmpty() }.forEach { chatRepository.refreshMessages(it) }
                                    }
                                }
                            }

                            val membersJob = launch {
                                membersFlow.onEach { logEvent("chat_room_members", it) }.debounce(500.milliseconds).collect {
                                    runCatching { chatRepository.refreshRooms() }
                                }
                            }

                            val requestsJob = launch {
                                requestsFlow.onEach { logEvent("seat_requests", it) }.debounce(500.milliseconds).collect {
                                    runCatching {
                                        seatRequestRepository.refresh()
                                        commutePostRepository.refreshMyPosts()
                                    }
                                }
                            }

                            val bookingsJob = launch {
                                bookingsFlow.onEach { logEvent("bookings", it) }.debounce(500.milliseconds).collect {
                                    runCatching {
                                        bookingRepository.refresh()
                                        commutePostRepository.refreshMyPosts()
                                    }
                                }
                            }

                            val networkJob = launch {
                                networkMonitor.isOnline.collect { isOnline ->
                                    if (isOnline) {
                                        runCatching {
                                            chatRepository.refreshRooms()
                                            seatRequestRepository.refresh()
                                            bookingRepository.refresh()
                                            commutePostRepository.refreshMyPosts()
                                        }
                                    }
                                }
                            }

                            joinAll(statusJob, chatCollectJob, chatRefreshJob, membersJob, requestsJob, bookingsJob, networkJob)
                        } catch (e: Throwable) {
                            if (e is CancellationException) throw e
                            Logger.w(e) { "Realtime failed for user $userId" }
                        } finally {
                            runCatching { supabase.realtime.removeChannel(channel) }
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    /** Table and event type only — never message content. */
    private fun logEvent(table: String, action: PostgresAction) {
        Logger.withTag("Realtime").i { "event: $table ${action::class.simpleName}" }
    }
}
