package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.time.Instant

@Entity(tableName = "feed_queries")
data class FeedQueryEntity(
    @PrimaryKey val queryKey: String,
    val filterJson: String,
    val fetchedAt: Instant,
    val staleAfterSeconds: Long,
)
