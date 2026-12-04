package org.onmyway.project.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import org.onmyway.project.data.remote.ProfileDto
import org.onmyway.project.data.remote.VerificationDto
import org.onmyway.project.domain.model.SyncStatus
import org.onmyway.project.domain.model.VerificationStatus

class ProfileMapperTest {

    private val now = Instant.fromEpochMilliseconds(5000000L)

    @Test
    fun dtoToEntityToDomainRoundTrip() {
        val dto = ProfileDto(
            id = "u100",
            displayName = "Sana Malik",
            bio = "Daily commute Islamabad",
            avatarUrl = "https://example.com/avatar.jpg",
            homeAreaTitle = "Jinnah Garden",
            phoneVerified = true,
            cnicVerified = true,
            licenceVerified = true,
            hasVerifiedVehicle = true,
            version = 3L,
            updatedAt = now,
        )

        val entity = dto.toEntity(emptyList(), now)

        assertEquals("u100", entity.id)
        assertEquals("Sana Malik", entity.displayName)
        assertEquals("Daily commute Islamabad", entity.bio)
        assertEquals("https://example.com/avatar.jpg", entity.avatarUrl)
        assertEquals("Jinnah Garden", entity.homeAreaTitle)
        assertTrue(entity.phoneVerified)
        assertEquals(VerificationStatus.APPROVED, entity.verificationStatus)
        assertTrue(entity.licenceVerified)
        assertTrue(entity.hasVerifiedVehicle)
        assertEquals(SyncStatus.SYNCED, entity.syncStatus)

        val domain = entity.toDomain()

        assertEquals("u100", domain.id)
        assertEquals("Sana Malik", domain.displayName)
        assertEquals("Daily commute Islamabad", domain.bio)
        assertEquals("https://example.com/avatar.jpg", domain.avatarUrl)
        assertEquals("Jinnah Garden", domain.homeAreaTitle)
        assertTrue(domain.phoneVerified)
        assertEquals(VerificationStatus.APPROVED, domain.cnicStatus)
        assertTrue(domain.licenceVerified)
        assertTrue(domain.canOfferRides)
    }

    @Test
    fun cnicVerifiedTrueOverridesVerificationRows() {
        val dto = ProfileDto(
            id = "u200",
            displayName = "Tariq",
            bio = null,
            avatarUrl = null,
            homeAreaTitle = null,
            phoneVerified = false,
            cnicVerified = true,
            licenceVerified = false,
            hasVerifiedVehicle = false,
            version = 1L,
            updatedAt = now,
        )
        val verifications = listOf(
            VerificationDto(kind = "cnic", status = "rejected")
        )

        val entity = dto.toEntity(verifications, now)
        assertEquals(VerificationStatus.APPROVED, entity.verificationStatus)
    }

    @Test
    fun cnicVerifiedFalseUsesVerificationRowStatus() {
        val dto = ProfileDto(
            id = "u300",
            displayName = "Usman",
            bio = null,
            avatarUrl = null,
            homeAreaTitle = null,
            phoneVerified = false,
            cnicVerified = false,
            licenceVerified = false,
            hasVerifiedVehicle = false,
            version = 1L,
            updatedAt = now,
        )
        val verifications = listOf(
            VerificationDto(kind = "cnic", status = "submitted")
        )

        val entity = dto.toEntity(verifications, now)
        assertEquals(VerificationStatus.SUBMITTED, entity.verificationStatus)
    }
}
