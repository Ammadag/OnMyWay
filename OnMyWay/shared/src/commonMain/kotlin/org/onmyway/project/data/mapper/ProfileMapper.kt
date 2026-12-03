package org.onmyway.project.data.mapper

import org.onmyway.project.data.local.entity.ProfileEntity
import org.onmyway.project.domain.model.Profile

fun ProfileEntity.toDomain(): Profile = Profile(
    id = id,
    displayName = displayName,
    bio = bio,
    avatarUrl = avatarUrl,
    verificationStatus = verificationStatus,
    canOfferRides = hasVerifiedVehicle,
)
