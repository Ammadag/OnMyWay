package org.onmyway.project.data.sync

import org.onmyway.project.data.local.entity.SyncOutboxEntity

sealed interface CoalesceResult {
    data class Insert(val item: SyncOutboxEntity) : CoalesceResult
    data class Replace(val existingId: String, val item: SyncOutboxEntity) : CoalesceResult
    data class DropBoth(val existingId: String) : CoalesceResult
}

object OutboxCoalescer {
    fun coalesce(existingPending: SyncOutboxEntity?, incoming: SyncOutboxEntity): CoalesceResult {
        if (existingPending == null) return CoalesceResult.Insert(incoming)

        if (incoming.operation == OutboxOperation.SEND_CHAT_MESSAGE) {
            return CoalesceResult.Insert(incoming)
        }

        if (incoming.operation == OutboxOperation.MARK_CHAT_READ) {
            return if (existingPending.operation == OutboxOperation.MARK_CHAT_READ) {
                CoalesceResult.Replace(existingPending.id, incoming)
            } else {
                CoalesceResult.Insert(incoming)
            }
        }

        return when (existingPending.operation) {
            OutboxOperation.CREATE -> when (incoming.operation) {
                OutboxOperation.UPDATE -> CoalesceResult.Replace(
                    existingPending.id,
                    existingPending.copy(
                        payloadJson = incoming.payloadJson,
                        updatedAt = incoming.updatedAt,
                    ),
                )
                OutboxOperation.DELETE -> CoalesceResult.DropBoth(existingPending.id)
                else -> CoalesceResult.Insert(incoming)
            }
            OutboxOperation.UPDATE -> when (incoming.operation) {
                OutboxOperation.UPDATE -> CoalesceResult.Replace(existingPending.id, incoming)
                OutboxOperation.DELETE -> CoalesceResult.Replace(existingPending.id, incoming)
                else -> CoalesceResult.Insert(incoming)
            }
            else -> CoalesceResult.Insert(incoming)
        }
    }
}
