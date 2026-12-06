package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.common.IdGenerator
import org.onmyway.project.core.media.compressForUpload
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.remote.InsertVehicleDto
import org.onmyway.project.data.remote.VerificationRemoteDataSource
import org.onmyway.project.domain.model.Vehicle
import org.onmyway.project.domain.model.VehicleDraft
import org.onmyway.project.domain.model.Verification
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.model.VerificationStatus
import org.onmyway.project.domain.repository.AuthRepository
import org.onmyway.project.domain.repository.ProfileRepository
import org.onmyway.project.domain.repository.VerificationRepository

class VerificationRepositoryImpl(
    private val remote: VerificationRemoteDataSource,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val networkMonitor: NetworkMonitor,
    private val idGenerator: IdGenerator,
) : VerificationRepository {

    private val _verifications = MutableStateFlow<List<Verification>>(emptyList())
    override val verifications: StateFlow<List<Verification>> = _verifications.asStateFlow()

    private val _vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    override val vehicles: StateFlow<List<Vehicle>> = _vehicles.asStateFlow()

    override suspend fun refresh(): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val vDtos = remote.getVerifications()
            val mappedVs = vDtos.map { dto ->
                Verification(
                    id = dto.id,
                    kind = when (dto.kind.lowercase()) {
                        "phone" -> VerificationKind.PHONE
                        "cnic" -> VerificationKind.CNIC
                        "licence" -> VerificationKind.LICENCE
                        else -> VerificationKind.VEHICLE
                    },
                    vehicleId = dto.vehicleId,
                    status = mapStatus(dto.status),
                    documentCount = dto.documentPaths.size,
                    rejectionReason = dto.rejectionReason,
                    submittedAt = dto.submittedAt,
                    reviewedAt = dto.reviewedAt,
                    expiresOn = dto.expiresOn,
                )
            }
            _verifications.value = mappedVs

            val vehDtos = remote.getVehicles()
            val mappedVehs = vehDtos.map { dto ->
                Vehicle(
                    id = dto.id,
                    makeModel = dto.makeModel,
                    color = dto.color,
                    registrationNumber = dto.registrationNumber,
                    seatsTotal = dto.seatsTotal,
                    acAvailable = dto.acAvailable,
                    isVerified = dto.isVerified,
                )
            }
            _vehicles.value = mappedVehs

            val me = authRepository.currentUserId()
            if (me != null) {
                profileRepository.refreshProfile(me)
            }

            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun uploadDocument(kind: VerificationKind, image: ByteArray): AppResult<String> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val compressed = compressForUpload(image)
            if (compressed.size > 5 * 1024 * 1024) {
                AppResult.Error(AppError.Validation(mapOf("image" to "Image exceeds 5 MB size limit.")))
            } else {
                val userId = authRepository.currentUserId() ?: return AppResult.Error(AppError.Auth("Not signed in"))
                val kindStr = kind.name.lowercase()
                val uuid = idGenerator.newId()
                val path = "$userId/$kindStr/$uuid.jpg"

                remote.uploadDocument(path, compressed)
                AppResult.Success(path)
            }
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun submit(
        kind: VerificationKind,
        documentPaths: List<String>,
        vehicleId: String?
    ): AppResult<Unit> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val kindStr = kind.name.lowercase()
            val existing = _verifications.value.firstOrNull {
                it.kind == kind && (kind != VerificationKind.VEHICLE || it.vehicleId == vehicleId)
            }
            val editable = existing == null ||
                existing.status == VerificationStatus.DRAFT || existing.status == VerificationStatus.REJECTED ||
                existing.status == VerificationStatus.EXPIRED
            if (!editable) {
                return AppResult.Error(AppError.Validation(mapOf("verification" to "This is already submitted.")))
            }

            remote.submit(
                kind = kindStr,
                status = "submitted",
                documentPaths = documentPaths,
                vehicleId = vehicleId,
                existingId = existing?.id,
            )
            refresh()
            AppResult.Success(Unit)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    override suspend fun saveVehicle(vehicle: VehicleDraft): AppResult<String> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            val dto = InsertVehicleDto(
                makeModel = vehicle.makeModel,
                color = vehicle.color,
                registrationNumber = vehicle.registrationNumber,
                seatsTotal = vehicle.seatsTotal,
                acAvailable = vehicle.acAvailable,
            )
            val saved = remote.saveVehicle(vehicle.id, dto)
            refresh()
            AppResult.Success(saved.id)
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }

    private fun mapStatus(statusStr: String): VerificationStatus = when (statusStr.lowercase()) {
        "draft" -> VerificationStatus.DRAFT
        "submitted" -> VerificationStatus.SUBMITTED
        "under_review" -> VerificationStatus.UNDER_REVIEW
        "approved" -> VerificationStatus.APPROVED
        "rejected" -> VerificationStatus.REJECTED
        "expired" -> VerificationStatus.EXPIRED
        else -> VerificationStatus.NOT_SUBMITTED
    }
}
