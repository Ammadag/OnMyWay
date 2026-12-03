package org.onmyway.project.domain.service

interface PushTokenProvider {
    suspend fun currentToken(): String?
}
