package org.onmyway.project.feature.verification

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import org.onmyway.project.data.remote.UserVerificationDto
import org.onmyway.project.data.remote.VehicleDto

class VerificationDataTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun decodeUserVerificationDto() {
        val sampleJson = """
            {
                "id": "v1",
                "user_id": "u1",
                "kind": "cnic",
                "status": "submitted",
                "document_paths": ["u1/cnic/1.jpg", "u1/cnic/2.jpg"],
                "created_at": "2026-12-06T10:00:00Z"
            }
        """.trimIndent()

        val dto = json.decodeFromString<UserVerificationDto>(sampleJson)
        assertEquals("v1", dto.id)
        assertEquals("cnic", dto.kind)
        assertEquals("submitted", dto.status)
        assertEquals(2, dto.documentPaths.size)
    }

    @Test
    fun decodeVehicleDto() {
        val sampleJson = """
            {
                "id": "veh1",
                "owner_id": "u1",
                "make_model": "Honda Civic",
                "color": "White",
                "registration_number": "LEB-1234",
                "seats_total": 4,
                "ac_available": true,
                "is_verified": true,
                "created_at": "2026-12-06T10:00:00Z"
            }
        """.trimIndent()

        val dto = json.decodeFromString<VehicleDto>(sampleJson)
        assertEquals("veh1", dto.id)
        assertEquals("Honda Civic", dto.makeModel)
        assertEquals(4, dto.seatsTotal)
        assertEquals(true, dto.isVerified)
    }
}
