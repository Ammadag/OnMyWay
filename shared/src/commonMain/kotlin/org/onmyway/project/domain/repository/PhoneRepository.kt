package org.onmyway.project.domain.repository

import org.onmyway.project.core.common.AppResult

interface PhoneRepository {
    suspend fun requestCode(e164Phone: String): AppResult<Unit>
    suspend fun verifyCode(e164Phone: String, code: String): AppResult<Unit>
}
