package org.onmyway.project.data.mapper

import kotlin.time.Instant
import org.onmyway.project.data.local.entity.ProfileEntity
import org.onmyway.project.data.remote.ProfileDto
import org.onmyway.project.data.remote.VerificationDto
import org.onmyway.project.domain.model.Profile
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.model.VerificationStatus

fun ProfileEntity.toDomain(): Profile = Profile(
    id = id,
    displayName = displayName,
    bio = bio,
    avatarUrl = avatarUrl,
    homeAreaTitle = homeAreaTitle,
    phoneVerified = phoneVerified,
    cnicStatus = verificationStatus,
    licenceVerified = licenceVerified,
    canOfferRides = hasVerifiedVehicle,
)

fun ProfileDto.toEntity(verifications: List<VerificationDto>, now: Instant): ProfileEntity {
    val cnicVerification = verifications.firstOrNull { it.kind == "cnic" }
    val cnicStatus = when {
        cnicVerified -> VerificationStatus.APPROVED
        cnicVerification != null -> try {
            VerificationStatus.valueOf(cnicVerification.status.uppercase())
        } catch (_: IllegalArgumentException) {
            VerificationStatus.NOT_SUBMITTED
        }
        else -> VerificationStatus.NOT_SUBMITTED
    }
    return ProfileEntity(
        id = id,
        displayName = displayName,
        bio = bio,
        avatarUrl = avatarUrl,
        phoneVerified = phoneVerified,
        verificationStatus = cnicStatus,
        licenceVerified = licenceVerified,
        homeAreaTitle = homeAreaTitle,
        hasVerifiedVehicle = hasVerifiedVehicle,
        syncStatus = SyncStatus.SYNCED,
        version = version,
        createdAt = updatedAt,
        updatedAt = updatedAt,
        lastSyncedAt = now,
        deletedAt = null,
    )
}
