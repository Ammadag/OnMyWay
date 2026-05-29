package org.onmyway.project.domain.model

import kotlinx.datetime.Instant

data class Profile(
    val id: String,
    val fullName: String,
    val bio: String?,
    val avatarUrl: String?,
    val phoneNumber: String?,
    val email: String,
    val createdAt: Instant,
    val updatedAt: Instant
)
