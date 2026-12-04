package org.onmyway.project.domain.model

data class Profile(
    val id: String,
    val displayName: String,
    val bio: String?,
    val avatarUrl: String?,
    val homeAreaTitle: String?,
    val phoneVerified: Boolean,
    val cnicStatus: VerificationStatus,
    val licenceVerified: Boolean,
    val canOfferRides: Boolean, // has a verified vehicle
)
