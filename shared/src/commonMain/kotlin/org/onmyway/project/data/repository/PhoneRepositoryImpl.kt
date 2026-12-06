package org.onmyway.project.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.OtpType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.PhoneRepository
import org.onmyway.project.domain.repository.ProfileRepository

class PhoneRepositoryImpl(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val networkMonitor: NetworkMonitor,
) : PhoneRepository {

    override suspend fun requestCode(e164Phone: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            supabase.auth.updateUser {
                phone = e164Phone
            }
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun verifyCode(e164Phone: String, code: String): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            supabase.auth.verifyPhoneOtp(
                type = OtpType.Phone.PHONE_CHANGE,
                phone = e164Phone,
                token = code,
            )
            val userId = authRepository.currentUserId()
            if (userId != null) {
                profileRepository.refreshProfile(userId)
            }
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}
