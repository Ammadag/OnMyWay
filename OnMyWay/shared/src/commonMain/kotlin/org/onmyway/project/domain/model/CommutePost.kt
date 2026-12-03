package org.onmyway.project.domain.model

import kotlin.time.Instant

/** A post owned by the current user. */
data class CommutePost(
    val id: String,
    val ownerId: String,
    val type: CommutePostType,
    val pickup: Place,
    val dropOff: Place,
    val schedule: CommuteSchedule,
    val note: String?,
    val visibility: PostVisibility,
    val status: CommutePostStatus,
    val details: CommutePostDetails,
    val syncStatus: SyncStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** What the user fills in when creating/editing a post. No id, status or timestamps. */
data class CommutePostDraft(
    val type: CommutePostType,
    val pickup: Place,
    val dropOff: Place,
    val schedule: CommuteSchedule,
    val note: String?,
    val visibility: PostVisibility,
    val details: CommutePostDetails,
)
