package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.time.Instant
import org.onmyway.project.domain.model.SyncStatus

@Entity(tableName = "chat_messages", indices = [Index(value = ["roomId", "sentAt"])])
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val roomId: String,
    val senderId: String,
    val body: String,
    val sentAt: Instant,
    val syncStatus: SyncStatus,
)
