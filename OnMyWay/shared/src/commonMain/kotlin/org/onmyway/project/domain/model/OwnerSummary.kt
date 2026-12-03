package org.onmyway.project.domain.model

data class OwnerSummary(
    val id: String,
    val displayName: String,
    val avatarUrl: String?,
    val verified: Boolean,
)
