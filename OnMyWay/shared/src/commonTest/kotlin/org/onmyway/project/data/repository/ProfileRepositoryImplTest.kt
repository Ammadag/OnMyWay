package org.onmyway.project.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.local.entity.ProfileEntity
import org.onmyway.project.data.remote.ProfileDto
import org.onmyway.project.data.remote.ProfileRemoteDataSource
import org.onmyway.project.data.remote.VerificationDto
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.model.VerificationStatus

private class FakeProfileDao : ProfileDao {
    val profiles = mutableMapOf<String, ProfileEntity>()
    val flows = mutableMapOf<String, MutableStateFlow<ProfileEntity?>>()

    override fun observe(id: String): Flow<ProfileEntity?> {
        return flows.getOrPut(id) { MutableStateFlow(profiles[id]) }
    }

    override suspend fun upsert(profile: ProfileEntity) {
        profiles[profile.id] = profile
        flows.getOrPut(profile.id) { MutableStateFlow(null) }.value = profile
    }

    override suspend fun deleteAll() {
        profiles.clear()
        flows.values.forEach { it.value = null }
    }
}

private class FakeProfileRemoteDataSource : ProfileRemoteDataSource {
    var profileToReturn: ProfileDto? = null
    var verificationsToReturn: List<VerificationDto> = emptyList()

    override suspend fun fetchProfile(userId: String): ProfileDto? = profileToReturn
    override suspend fun fetchMyVerifications(): List<VerificationDto> = verificationsToReturn
}

class ProfileRepositoryImplTest {

    private val now = Instant.fromEpochMilliseconds(1000000L)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    @Test
    fun refreshUpsertsSyncedEntityWithMappedCnicStatus() = runTest {
        val dao = FakeProfileDao()
        val remote = FakeProfileRemoteDataSource().apply {
            profileToReturn = ProfileDto(
                id = "u1",
                displayName = "Ali Khan",
                bio = "Commuter",
                avatarUrl = null,
                homeAreaTitle = "Pashawar",
                phoneVerified = true,
                cnicVerified = false,
                licenceVerified = true,
                hasVerifiedVehicle = true,
                version = 1L,
                updatedAt = now,
            )
            verificationsToReturn = listOf(
                VerificationDto(kind = "cnic", status = "under_review")
            )
        }
        val repo = ProfileRepositoryImpl(dao, remote, clock)

        val result = repo.refreshProfile("u1")

        assertTrue(result is AppResult.Success)
        val local = dao.profiles["u1"]
        assertNotNull(local)
        assertEquals("Ali Khan", local.displayName)
        assertEquals(VerificationStatus.UNDER_REVIEW, local.verificationStatus)
        assertEquals(SyncStatus.SYNCED, local.syncStatus)
    }

    @Test
    fun refreshDoesNotOverwritePendingLocalRow() = runTest {
        val dao = FakeProfileDao()
        val pendingEntity = ProfileEntity(
            id = "u1",
            displayName = "Ali Local Pending",
            bio = null,
            avatarUrl = null,
            phoneVerified = false,
            verificationStatus = VerificationStatus.NOT_SUBMITTED,
            licenceVerified = false,
            homeAreaTitle = null,
            hasVerifiedVehicle = false,
            syncStatus = SyncStatus.PENDING,
            version = 1L,
            createdAt = now,
            updatedAt = now,
            lastSyncedAt = null,
            deletedAt = null,
        )
        dao.upsert(pendingEntity)

        val remote = FakeProfileRemoteDataSource().apply {
            profileToReturn = ProfileDto(
                id = "u1",
                displayName = "Ali Remote Overwrite",
                bio = null,
                avatarUrl = null,
                homeAreaTitle = null,
                phoneVerified = true,
                cnicVerified = true,
                licenceVerified = true,
                hasVerifiedVehicle = true,
                version = 2L,
                updatedAt = now,
            )
        }
        val repo = ProfileRepositoryImpl(dao, remote, clock)

        val result = repo.refreshProfile("u1")

        assertTrue(result is AppResult.Success)
        val local = dao.profiles["u1"]
        assertNotNull(local)
        assertEquals("Ali Local Pending", local.displayName)
        assertEquals(SyncStatus.PENDING, local.syncStatus)
    }

    @Test
    fun refreshRemoteNullReturnsNotFound() = runTest {
        val dao = FakeProfileDao()
        val remote = FakeProfileRemoteDataSource().apply {
            profileToReturn = null
        }
        val repo = ProfileRepositoryImpl(dao, remote, clock)

        val result = repo.refreshProfile("u1")

        assertTrue(result is AppResult.Error)
        assertEquals(AppError.NotFound, result.error)
    }
}
