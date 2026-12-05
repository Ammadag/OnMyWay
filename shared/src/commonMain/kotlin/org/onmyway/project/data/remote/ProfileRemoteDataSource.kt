package org.onmyway.project.data.remote

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val bio: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("home_area_title") val homeAreaTitle: String? = null,
    @SerialName("phone_verified") val phoneVerified: Boolean = false,
    @SerialName("cnic_verified") val cnicVerified: Boolean = false,
    @SerialName("licence_verified") val licenceVerified: Boolean = false,
    @SerialName("has_verified_vehicle") val hasVerifiedVehicle: Boolean = false,
    val version: Long,
    @SerialName("updated_at") val updatedAt: Instant,
)

@Serializable
data class VerificationDto(val kind: String, val status: String)

interface ProfileRemoteDataSource {
    suspend fun fetchProfile(userId: String): ProfileDto?
    suspend fun fetchMyVerifications(): List<VerificationDto>
}

class SupabaseProfileRemoteDataSource(private val supabase: SupabaseClient) : ProfileRemoteDataSource {
    override suspend fun fetchProfile(userId: String): ProfileDto? =
        supabase.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull<ProfileDto>()

    override suspend fun fetchMyVerifications(): List<VerificationDto> =
        supabase.from("user_verifications").select(Columns.list("kind", "status")).decodeList<VerificationDto>()
}
