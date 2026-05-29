package org.onmyway.project.domain.repository

interface SyncRepository {
    suspend fun syncOutbox()
    suspend fun fullSync()
}
