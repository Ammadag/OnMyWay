package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Instant

data class UpsertResult(val version: Long, val availableSeats: Int?)

@Serializable
private data class UpsertResponseDto(
    val version: Long,
    @SerialName("available_seats") val availableSeats: Int? = null,
)

@Serializable
data class MyPostDto(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("post_type") val postType: String,
    @SerialName("pickup_title") val pickupTitle: String,
    @SerialName("pickup_lat") val pickupLat: Double,
    @SerialName("pickup_lng") val pickupLng: Double,
    @SerialName("dropoff_title") val dropOffTitle: String,
    @SerialName("dropoff_lat") val dropOffLat: Double,
    @SerialName("dropoff_lng") val dropOffLng: Double,
    @SerialName("departure_from") val departureFrom: String,
    @SerialName("departure_to") val departureTo: String,
    @SerialName("commute_days") val commuteDays: Int,
    @SerialName("time_zone_id") val timeZoneId: String,
    val note: String? = null,
    val visibility: String,
    val status: String,
    val version: Long,
    @SerialName("created_at") val createdAt: Instant,
    @SerialName("updated_at") val updatedAt: Instant,
    @SerialName("deleted_at") val deletedAt: Instant? = null,
    @SerialName("ride_offer_details") val offer: OfferDto? = null,
    @SerialName("ride_request_details") val request: RequestDto? = null,
)

@Serializable
data class OfferDto(
    @SerialName("vehicle_id") val vehicleId: String? = null,
    @SerialName("total_seats") val totalSeats: Int,
    @SerialName("available_seats") val availableSeats: Int,
    @SerialName("fuel_share_suggestion_pkr") val fuelShareSuggestionPkr: Long? = null,
    @SerialName("pickup_radius_m") val pickupRadiusMeters: Int = 500,
    @SerialName("dropoff_radius_m") val dropOffRadiusMeters: Int = 500,
    @SerialName("ac_available") val acAvailable: Boolean = false,
    @SerialName("smoking_allowed") val smokingAllowed: Boolean = false,
)

@Serializable
data class RequestDto(
    @SerialName("seats_needed") val seatsNeeded: Int = 1,
    @SerialName("budget_min_pkr") val budgetMinPkr: Long? = null,
    @SerialName("budget_max_pkr") val budgetMaxPkr: Long? = null,
    @SerialName("latest_arrival") val latestArrival: String? = null,
    @SerialName("can_walk_to_pickup") val canWalkToPickup: Boolean = true,
)

interface CommutePostRemoteDataSource {
    suspend fun upsert(post: JsonObject, expectedVersion: Long?): UpsertResult
    suspend fun delete(postId: String)
    suspend fun fetchMine(): List<MyPostDto>
}

class SupabaseCommutePostRemoteDataSource(
    private val supabase: SupabaseClient,
) : CommutePostRemoteDataSource {

    override suspend fun upsert(post: JsonObject, expectedVersion: Long?): UpsertResult {
        val result = supabase.postgrest.rpc(
            function = "upsert_my_commute_post",
            parameters = buildJsonObject {
                put("p_post", post)
                put("p_expected_version", expectedVersion?.let { JsonPrimitive(it) } ?: JsonNull)
            }
        ).decodeAs<UpsertResponseDto>()
        return UpsertResult(version = result.version, availableSeats = result.availableSeats)
    }

    override suspend fun delete(postId: String) {
        supabase.postgrest.rpc(
            function = "delete_my_commute_post",
            parameters = buildJsonObject {
                put("p_id", postId)
                put("p_expected_version", JsonNull)
            }
        )
    }

    override suspend fun fetchMine(): List<MyPostDto> =
        supabase.from("commute_posts")
            .select(Columns.raw("*, ride_offer_details(*), ride_request_details(*)")) {
                filter { exact("deleted_at", null) }
            }
            .decodeList<MyPostDto>()
}
