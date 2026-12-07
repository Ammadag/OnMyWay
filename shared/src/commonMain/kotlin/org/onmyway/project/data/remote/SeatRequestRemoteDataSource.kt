package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class SeatRequestDto(
    @SerialName("id") val requestId: String,
    @SerialName("post_id") val postId: String,
    val seats: Int,
    val message: String? = null,
    val status: String,
    @SerialName("is_incoming") val isIncoming: Boolean,
    @SerialName("other_user_id") val otherUserId: String,
    @SerialName("other_display_name") val otherDisplayName: String,
    @SerialName("other_avatar_url") val otherAvatarUrl: String? = null,
    @SerialName("other_verified") val otherVerified: Boolean = false,
    @SerialName("other_deleted") val otherDeleted: Boolean = false,
    @SerialName("post_type") val postType: String,
    @SerialName("pickup_title") val approxPickupTitle: String,
    @SerialName("dropoff_title") val approxDropOffTitle: String,
    @SerialName("departure_from") val departureFrom: String,
    @SerialName("departure_to") val departureTo: String,
    @SerialName("commute_days") val commuteDays: Int,
    @SerialName("booking_id") val bookingId: String? = null,
    @SerialName("room_id") val roomId: String? = null,
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("updated_at") val updatedAt: Instant,
)

interface SeatRequestRemoteDataSource {
    suspend fun mine(): List<SeatRequestDto>
    suspend fun request(id: String, postId: String, seats: Int, message: String?)
    suspend fun approve(id: String): String
    suspend fun reject(id: String)
    suspend fun cancel(id: String)
}

class SupabaseSeatRequestRemoteDataSource(
    private val supabase: SupabaseClient
) : SeatRequestRemoteDataSource {

    override suspend fun mine(): List<SeatRequestDto> =
        supabase.postgrest.rpc("my_seat_requests").decodeList()

    override suspend fun request(id: String, postId: String, seats: Int, message: String?) {
        val params = buildJsonObject {
            put("p_request_id", id)
            put("p_post_id", postId)
            put("p_seats", seats)
            put("p_message", message)
        }
        supabase.postgrest.rpc("request_seat", params)
    }

    override suspend fun approve(id: String): String {
        val params = buildJsonObject {
            put("p_request_id", id)
        }
        val result = supabase.postgrest.rpc("approve_seat_request", params).decodeAs<JsonObject>()
        return result["room_id"]!!.jsonPrimitive.content
    }

    override suspend fun reject(id: String) {
        val params = buildJsonObject {
            put("p_request_id", id)
        }
        supabase.postgrest.rpc("reject_seat_request", params)
    }

    override suspend fun cancel(id: String) {
        val params = buildJsonObject {
            put("p_request_id", id)
        }
        supabase.postgrest.rpc("cancel_seat_request", params)
    }
}
