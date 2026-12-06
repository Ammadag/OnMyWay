package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class ChatRoomDto(
    // my_chat_rooms returns the room id as "room_id" (supabase/README.md)
    @SerialName("room_id") val id: String,
    @SerialName("post_id") val postId: String? = null,
    @SerialName("other_user_id") val otherUserId: String,
    @SerialName("other_display_name") val otherDisplayName: String,
    @SerialName("other_avatar_url") val otherAvatarUrl: String? = null,
    @SerialName("other_verified") val otherVerified: Boolean = false,
    @SerialName("pickup_title") val pickupTitle: String? = null,
    @SerialName("dropoff_title") val dropOffTitle: String? = null,
    @SerialName("last_message_body") val lastMessageBody: String? = null,
    @SerialName("last_message_sender_id") val lastMessageSenderId: String? = null,
    @SerialName("last_message_at") val lastMessageAt: Instant? = null,
    @SerialName("my_last_read_at") val myLastReadAt: Instant? = null,
    @SerialName("other_last_read_at") val otherLastReadAt: Instant? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("created_at") val createdAt: Instant,
)

@Serializable
data class ChatMessageDto(
    val id: String,
    @SerialName("room_id") val roomId: String,
    @SerialName("sender_id") val senderId: String,
    val body: String,
    @SerialName("created_at") val createdAt: Instant,
)

interface ChatRemoteDataSource {
    suspend fun myRooms(): List<ChatRoomDto>
    suspend fun latestMessages(roomId: String, limit: Int = 50): List<ChatMessageDto>
    suspend fun messagesBefore(roomId: String, before: Instant, limit: Int = 50): List<ChatMessageDto>
    suspend fun send(id: String, roomId: String, body: String): ChatMessageDto
    suspend fun markRead(roomId: String, readAt: Instant)
    suspend fun openRoomForPost(postId: String): String
    suspend fun openRoomForRequest(requestId: String): String
}

class SupabaseChatRemoteDataSource(
    private val supabase: SupabaseClient
) : ChatRemoteDataSource {

    override suspend fun myRooms(): List<ChatRoomDto> =
        supabase.postgrest.rpc("my_chat_rooms").decodeList()

    override suspend fun latestMessages(roomId: String, limit: Int): List<ChatMessageDto> =
        supabase.postgrest.from("chat_messages")
            .select {
                filter { eq("room_id", roomId) }
                order("created_at", order = Order.DESCENDING)
                limit(limit.toLong())
            }.decodeList()

    override suspend fun messagesBefore(roomId: String, before: Instant, limit: Int): List<ChatMessageDto> =
        supabase.postgrest.from("chat_messages")
            .select {
                filter {
                    eq("room_id", roomId)
                    lt("created_at", before)
                }
                order("created_at", order = Order.DESCENDING)
                limit(limit.toLong())
            }.decodeList()

    override suspend fun send(id: String, roomId: String, body: String): ChatMessageDto {
        val params = buildJsonObject {
            put("p_id", id)
            put("p_room_id", roomId)
            put("p_body", body)
        }
        return supabase.postgrest.rpc("send_chat_message", params).decodeAs()
    }

    override suspend fun markRead(roomId: String, readAt: Instant) {
        val params = buildJsonObject {
            put("p_room_id", roomId)
            put("p_read_at", readAt.toString())
        }
        supabase.postgrest.rpc("mark_chat_read", params)
    }

    override suspend fun openRoomForPost(postId: String): String {
        val params = buildJsonObject {
            put("p_post_id", postId)
        }
        return supabase.postgrest.rpc("open_chat_room", params).decodeAs()
    }

    override suspend fun openRoomForRequest(requestId: String): String {
        val params = buildJsonObject {
            put("p_request_id", requestId)
        }
        return supabase.postgrest.rpc("open_request_chat", params).decodeAs()
    }
}
