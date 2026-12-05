package org.onmyway.project.data.sync

enum class OutboxOperation { CREATE, UPDATE, DELETE, SEND_CHAT_MESSAGE, MARK_CHAT_READ }
enum class SyncEntityType { COMMUTE_POST, PROFILE, CHAT_MESSAGE }
enum class OutboxStatus { PENDING, IN_FLIGHT, FAILED_RETRYABLE, FAILED_PERMANENT }
