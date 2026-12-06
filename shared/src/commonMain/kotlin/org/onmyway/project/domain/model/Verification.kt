package org.onmyway.project.domain.model

import kotlin.time.Instant

enum class VerificationKind {
    PHONE, CNIC, LICENCE, VEHICLE
}

data class Verification(
    val id: String,
    val kind: VerificationKind,
    val vehicleId: String? = null,
    val status: VerificationStatus,
    val documentCount: Int = 0,
    val rejectionReason: String? = null,
    val submittedAt: Instant? = null,
    val reviewedAt: Instant? = null,
    /** Driving licence: the expiry date recorded at review. */
    val expiresOn: kotlinx.datetime.LocalDate? = null,
)

data class Vehicle(
    val id: String,
    val makeModel: String,
    val color: String,
    val registrationNumber: String,
    val seatsTotal: Int,
    val acAvailable: Boolean,
    val isVerified: Boolean,
)

data class VehicleDraft(
    val id: String? = null,
    val makeModel: String,
    val color: String,
    val registrationNumber: String,
    val seatsTotal: Int,
    val acAvailable: Boolean,
)
