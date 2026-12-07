package org.onmyway.project.domain.repository

import org.onmyway.project.core.common.AppResult

/** Deleting the member's own account (Google Play / App Store requirement). Online only. */
interface AccountRepository {
    /**
     * Deletes the account on the server (posts, chats, documents, login) and wipes this phone's
     * local data. The session is kept until [endSessionAfterDeletion] so the app can confirm first.
     * Returns `AppError.Offline` when offline.
     */
    suspend fun deleteAccount(): AppResult<Unit>

    /** Signs out locally after a deletion (the login no longer exists, so no server call). */
    suspend fun endSessionAfterDeletion()
}
