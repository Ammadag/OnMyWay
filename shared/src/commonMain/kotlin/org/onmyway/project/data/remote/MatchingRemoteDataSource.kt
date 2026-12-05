package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlin.time.Instant
import kotlinx.datetime.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.onmyway.project.core.database.RoomTypeConverters
import org.onmyway.project.data.local.entity.FeedPostEntity
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.domain.model.CommutePostStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.FeedFilter
import org.onmyway.project.domain.model.FeedPost

@Serializable
data class FeedPostDto(
    @SerialName("post_id") val postId: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("owner_display_name") val ownerDisplayName: String,
    @SerialName("owner_avatar_url") val ownerAvatarUrl: String? = null,
    @SerialName("owner_verified") val ownerVerified: Boolean = false,
    @SerialName("owner_rating") val ownerRating: Double? = null,
    @SerialName("owner_completed_commutes") val ownerCompletedCommutes: Int? = null,
    @SerialName("post_type") val postType: String,
    val status: String,
    @SerialName("approx_pickup_title") val approxPickupTitle: String,
    @SerialName("approx_pickup_lat") val approxPickupLat: Double,
    @SerialName("approx_pickup_lng") val approxPickupLng: Double,
    @SerialName("approx_dropoff_title") val approxDropOffTitle: String,
    @SerialName("approx_dropoff_lat") val approxDropOffLat: Double,
    @SerialName("approx_dropoff_lng") val approxDropOffLng: Double,
    @SerialName("departure_from") val departureFrom: String,      // "08:00:00"
    @SerialName("departure_to") val departureTo: String,
    @SerialName("commute_days") val commuteDays: Int,
    @SerialName("time_zone_id") val timeZoneId: String = "Asia/Karachi",
    val note: String? = null,
    @SerialName("available_seats") val availableSeats: Int? = null,
    @SerialName("total_seats") val totalSeats: Int? = null,
    @SerialName("fuel_share_suggestion_pkr") val fuelShareSuggestionPkr: Long? = null,
    @SerialName("ac_available") val acAvailable: Boolean? = null,
    @SerialName("smoking_allowed") val smokingAllowed: Boolean? = null,
    @SerialName("seats_needed") val seatsNeeded: Int? = null,
    @SerialName("budget_min_pkr") val budgetMinPkr: Long? = null,
    @SerialName("budget_max_pkr") val budgetMaxPkr: Long? = null,
    @SerialName("latest_arrival") val latestArrival: String? = null,
    @SerialName("can_walk_to_pickup") val canWalkToPickup: Boolean? = null,
    @SerialName("pickup_distance_m") val pickupDistanceMeters: Int? = null,
    @SerialName("server_updated_at") val serverUpdatedAt: Instant,
)

fun FeedPostDto.toEntity(queryKey: String, position: Int): FeedPostEntity {
    val converters = RoomTypeConverters()
    val typeEnum = try {
        CommutePostType.valueOf(postType.uppercase())
    } catch (_: Exception) {
        CommutePostType.RIDE_OFFER
    }
    val statusEnum = try {
        CommutePostStatus.valueOf(status.uppercase())
    } catch (_: Exception) {
        CommutePostStatus.ACTIVE
    }

    return FeedPostEntity(
        queryKey = queryKey,
        postId = postId,
        position = position,
        ownerId = ownerId,
        ownerDisplayName = ownerDisplayName,
        ownerAvatarUrl = ownerAvatarUrl,
        ownerVerified = ownerVerified,
        postType = typeEnum,
        approxPickupTitle = approxPickupTitle,
        approxPickupLat = approxPickupLat,
        approxPickupLng = approxPickupLng,
        approxDropOffTitle = approxDropOffTitle,
        approxDropOffLat = approxDropOffLat,
        approxDropOffLng = approxDropOffLng,
        departureFrom = LocalTime.parse(departureFrom.take(5)),
        departureTo = LocalTime.parse(departureTo.take(5)),
        commuteDays = converters.maskToDays(commuteDays),
        timeZoneId = timeZoneId,
        status = statusEnum,
        availableSeats = availableSeats,
        fuelShareSuggestionPkr = fuelShareSuggestionPkr,
        acAvailable = acAvailable,
        smokingAllowed = smokingAllowed,
        seatsNeeded = seatsNeeded,
        budgetMinPkr = budgetMinPkr,
        budgetMaxPkr = budgetMaxPkr,
        pickupDistanceMeters = pickupDistanceMeters,
        serverUpdatedAt = serverUpdatedAt,
        note = note,
        totalSeats = totalSeats,
        latestArrival = latestArrival?.let { LocalTime.parse(it.take(5)) },
        canWalkToPickup = canWalkToPickup,
        ownerRating = ownerRating,
        ownerCompletedCommutes = ownerCompletedCommutes,
    )
}

fun FeedPostDto.toDomain(): FeedPost = toEntity("detail", 0).toDomain()

interface MatchingRemoteDataSource {
    suspend fun matchFeed(filter: FeedFilter, limit: Int = 30): List<FeedPostDto>
    suspend fun getFeedPost(id: String): FeedPostDto?
}

class SupabaseMatchingRemoteDataSource(
    private val supabase: SupabaseClient
) : MatchingRemoteDataSource {

    override suspend fun matchFeed(filter: FeedFilter, limit: Int): List<FeedPostDto> {
        val converters = RoomTypeConverters()
        val daysMask = if (filter.days.isEmpty()) 127 else converters.daysToMask(filter.days)

        val params = buildJsonObject {
            filter.pickupNear.let {
                put("p_pickup_lat", it.latitude)
                put("p_pickup_lng", it.longitude)
                put("p_pickup_radius_m", filter.pickupRadiusMeters)
            }
            filter.dropOffNear?.let {
                put("p_dropoff_lat", it.latitude)
                put("p_dropoff_lng", it.longitude)
                put("p_dropoff_radius_m", filter.dropOffRadiusMeters)
            }
            filter.type?.let {
                val postTypeStr = when (it) {
                    CommutePostType.RIDE_OFFER -> "ride_offer"
                    CommutePostType.RIDE_REQUEST -> "ride_request"
                }
                put("p_post_type", postTypeStr)
            }
            filter.departureAround?.let {
                put("p_depart_around", it.toString().take(5))
            }
            put("p_days", daysMask)
            put("p_limit", limit)
        }

        return supabase.postgrest.rpc("match_feed", params).decodeList<FeedPostDto>()
    }

    override suspend fun getFeedPost(id: String): FeedPostDto? {
        val params = buildJsonObject {
            put("p_post_id", id)
        }
        return supabase.postgrest.rpc("get_feed_post", params).decodeList<FeedPostDto>().firstOrNull()
    }
}
