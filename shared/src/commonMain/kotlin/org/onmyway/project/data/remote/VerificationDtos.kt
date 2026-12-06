package org.onmyway.project.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class UserVerificationDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    val kind: String,
    @SerialName("vehicle_id") val vehicleId: String? = null,
    val status: String,
    @SerialName("document_paths") val documentPaths: List<String> = emptyList(),
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("submitted_at") val submittedAt: Instant? = null,
    @SerialName("reviewed_at") val reviewedAt: Instant? = null,
    @SerialName("expires_on") val expiresOn: kotlinx.datetime.LocalDate? = null,
    @SerialName("created_at") val createdAt: Instant,
)

@Serializable
data class VehicleDto(
    val id: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("make_model") val makeModel: String,
    val color: String,
    @SerialName("registration_number") val registrationNumber: String,
    @SerialName("seats_total") val seatsTotal: Int,
    @SerialName("ac_available") val acAvailable: Boolean,
    @SerialName("is_verified") val isVerified: Boolean,
    @SerialName("created_at") val createdAt: Instant,
)

@Serializable
data class InsertVehicleDto(
    @SerialName("make_model") val makeModel: String,
    val color: String,
    @SerialName("registration_number") val registrationNumber: String,
    @SerialName("seats_total") val seatsTotal: Int,
    @SerialName("ac_available") val acAvailable: Boolean,
)

@Serializable
data class InsertUserVerificationDto(
    val kind: String,
    @SerialName("vehicle_id") val vehicleId: String? = null,
    val status: String,
    @SerialName("document_paths") val documentPaths: List<String>,
)

@Serializable
data class UpdateUserVerificationDto(
    val status: String,
    @SerialName("document_paths") val documentPaths: List<String>,
)
