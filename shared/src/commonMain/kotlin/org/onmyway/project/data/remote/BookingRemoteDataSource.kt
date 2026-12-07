package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
data class BookingDto(
    @SerialName("id") val bookingId: String,
    @SerialName("seat_request_id") val seatRequestId: String,
    @SerialName("post_id") val postId: String,
    val seats: Int,
    val status: String,
    @SerialName("is_host") val isHost: Boolean,
    @SerialName("other_user_id") val otherUserId: String,
    @SerialName("other_display_name") val otherDisplayName: String,
    @SerialName("other_avatar_url") val otherAvatarUrl: String? = null,
    @SerialName("other_verified") val otherVerified: Boolean = false,
    @SerialName("other_deleted") val otherDeleted: Boolean = false,
    @SerialName("pickup_title") val approxPickupTitle: String,
    @SerialName("dropoff_title") val approxDropOffTitle: String,
    @SerialName("departure_from") val departureFrom: String,
    @SerialName("departure_to") val departureTo: String,
    @SerialName("commute_days") val commuteDays: Int,
    @SerialName("time_zone_id") val timeZoneId: String = "Asia/Karachi",
    @SerialName("vehicle_make_model") val vehicleMakeModel: String? = null,
    @SerialName("vehicle_color") val vehicleColor: String? = null,
    @SerialName("room_id") val roomId: String? = null,
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("updated_at") val updatedAt: Instant,
)

interface BookingRemoteDataSource {
    suspend fun mine(): List<BookingDto>
    suspend fun cancel(id: String)
}

class SupabaseBookingRemoteDataSource(
    private val supabase: SupabaseClient
) : BookingRemoteDataSource {

    override suspend fun mine(): List<BookingDto> =
        supabase.postgrest.rpc("my_bookings").decodeList()

    override suspend fun cancel(id: String) {
        val params = buildJsonObject {
            put("p_booking_id", id)
        }
        supabase.postgrest.rpc("cancel_booking", params)
    }
}
