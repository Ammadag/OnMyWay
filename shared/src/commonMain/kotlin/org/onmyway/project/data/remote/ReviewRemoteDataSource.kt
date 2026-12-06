package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@Serializable
data class ReviewItemDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val kind: String,
    val status: String,
    @SerialName("document_paths") val documentPaths: List<String> = emptyList(),
    @SerialName("submitted_at") val submittedAt: Instant? = null,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("member_since") val memberSince: Instant,
    @SerialName("cnic_verified") val cnicVerified: Boolean = false,
    @SerialName("licence_verified") val licenceVerified: Boolean = false,
    @SerialName("vehicle_id") val vehicleId: String? = null,
    @SerialName("vehicle_make_model") val vehicleMakeModel: String? = null,
    @SerialName("vehicle_color") val vehicleColor: String? = null,
    @SerialName("vehicle_registration") val vehicleRegistration: String? = null,
    @SerialName("vehicle_seats") val vehicleSeats: Int? = null,
)

interface ReviewRemoteDataSource {
    suspend fun isReviewer(): Boolean
    suspend fun queue(): List<ReviewItemDto>
    suspend fun signedUrl(path: String): String
    suspend fun decide(id: String, approve: Boolean, reason: String?, expiresOn: String? = null)
}

class SupabaseReviewRemoteDataSource(
    private val supabase: SupabaseClient,
) : ReviewRemoteDataSource {

    override suspend fun isReviewer(): Boolean =
        supabase.postgrest.rpc("is_reviewer").decodeAs()

    override suspend fun queue(): List<ReviewItemDto> =
        supabase.postgrest.rpc("review_queue").decodeList()

    override suspend fun signedUrl(path: String): String =
        supabase.storage.from("verification-docs").createSignedUrl(path, 10.minutes)

    override suspend fun decide(id: String, approve: Boolean, reason: String?, expiresOn: String?) {
        val params = buildJsonObject {
            put("p_id", id)
            put("p_approve", approve)
            put("p_reason", reason)
            put("p_expires_on", expiresOn)
        }
        supabase.postgrest.rpc("review_decide", params)
    }
}
