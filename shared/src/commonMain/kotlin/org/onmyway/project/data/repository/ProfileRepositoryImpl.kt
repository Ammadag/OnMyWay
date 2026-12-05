package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.mapper.toDomain
import org.onmyway.project.data.mapper.toEntity
import org.onmyway.project.data.remote.ProfileRemoteDataSource
import org.onmyway.project.domain.model.Profile
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.repository.ProfileRepository

class ProfileRepositoryImpl(
    private val profileDao: ProfileDao,
    private val remoteDataSource: ProfileRemoteDataSource,
    private val clock: Clock = Clock.System,
) : ProfileRepository {

    override fun observeProfile(userId: String): Flow<Profile?> =
        profileDao.observe(userId).map { it?.toDomain() }

    override suspend fun refreshProfile(userId: String): AppResult<Unit> = try {
        val dto = remoteDataSource.fetchProfile(userId)
            ?: return AppResult.Error(AppError.NotFound)
        val verifications = remoteDataSource.fetchMyVerifications()
        val local = profileDao.observe(userId).firstOrNull()

        if (local != null && local.syncStatus != SyncStatus.SYNCED) {
            // Offline-first rule: do not overwrite local unsynced pending row
            AppResult.Success(Unit)
        } else {
            profileDao.upsert(dto.toEntity(verifications, clock.now()))
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun updateMyProfile(displayName: String, bio: String?): AppResult<Unit> {
        // TODO(feature-profile-edit): local write + outbox
        return AppResult.Error(AppError.Unknown("Profile editing is not available yet"))
    }
}
