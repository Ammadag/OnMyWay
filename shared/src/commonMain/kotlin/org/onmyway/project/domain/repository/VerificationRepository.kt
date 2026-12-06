package org.onmyway.project.domain.repository

import kotlinx.coroutines.flow.StateFlow
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.domain.model.Vehicle
import org.onmyway.project.domain.model.VehicleDraft
import org.onmyway.project.domain.model.Verification
import org.onmyway.project.domain.model.VerificationKind

interface VerificationRepository {
    val verifications: StateFlow<List<Verification>>
    val vehicles: StateFlow<List<Vehicle>>
    suspend fun refresh(): AppResult<Unit>
    suspend fun uploadDocument(kind: VerificationKind, image: ByteArray): AppResult<String>
    suspend fun submit(kind: VerificationKind, documentPaths: List<String>, vehicleId: String? = null): AppResult<Unit>
    suspend fun saveVehicle(vehicle: VehicleDraft): AppResult<String>
}
