package org.onmyway.project.domain.model

data class OwnerSummary(
    val id: String,
    val displayName: String,
    val avatarUrl: String?,
    val verified: Boolean,
    /** The member deleted their account; shown as "Deleted member", no chat or new requests. */
    val deleted: Boolean = false,
)
