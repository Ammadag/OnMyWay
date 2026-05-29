package org.onmyway.project.core.database

enum class PendingAction {
    CREATE,
    UPDATE,
    DELETE,
    APPROVE_SEAT_REQUEST,
    REJECT_SEAT_REQUEST,
    SEND_MESSAGE,
    MARK_MESSAGE_READ,
    UPLOAD_DOCUMENT
}
