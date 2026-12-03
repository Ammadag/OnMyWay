package org.onmyway.project.domain.model

data class Profile(
    val id: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val verificationStatus: VerificationStatus,
    val canOfferRides: Boolean,   // = hasVerifiedVehicle
)
