package org.onmyway.project.domain.model

import kotlin.time.Instant

/** A verification waiting for a reviewer's decision. Only reviewers can load these. */
data class ReviewItem(
    val id: String,
    val userId: String,
    val kind: VerificationKind,
    val documentPaths: List<String>,
    val submittedAt: Instant?,
    val memberName: String,
    val memberSince: Instant,
    val cnicVerified: Boolean,
    val licenceVerified: Boolean,
    val vehicle: ReviewVehicle?,
)

data class ReviewVehicle(
    val makeModel: String,
    val color: String,
    val registrationNumber: String,
    val seats: Int,
)
