package org.onmyway.project.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.onmyway.project.core.common.AppError
import org.onmyway.project.core.common.AppResult
import org.onmyway.project.core.network.NetworkMonitor
import org.onmyway.project.core.network.toAppError
import org.onmyway.project.data.remote.ReviewItemDto
import org.onmyway.project.data.remote.ReviewRemoteDataSource
import org.onmyway.project.domain.model.ReviewItem
import org.onmyway.project.domain.model.ReviewVehicle
import org.onmyway.project.domain.model.VerificationKind
import org.onmyway.project.domain.repository.ReviewRepository

class ReviewRepositoryImpl(
    private val remote: ReviewRemoteDataSource,
    private val networkMonitor: NetworkMonitor,
) : ReviewRepository {

    override suspend fun isReviewer(): Boolean = try {
        networkMonitor.isOnline.first() && remote.isReviewer()
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        false
    }

    override suspend fun queue(): AppResult<List<ReviewItem>> = online {
        remote.queue().map { it.toDomain() }
    }

    override suspend fun documentUrl(path: String): AppResult<String> = online {
        remote.signedUrl(path)
    }

    override suspend fun approve(id: String, expiresOn: LocalDate?): AppResult<Unit> = online {
        remote.decide(id, approve = true, reason = null, expiresOn = expiresOn?.toString())
    }

    override suspend fun reject(id: String, reason: String): AppResult<Unit> {
        val trimmed = reason.trim()
        if (trimmed.isEmpty()) {
            return AppResult.Error(AppError.Validation(mapOf("reason" to "Give a reason the member can act on.")))
        }
        return online { remote.decide(id, approve = false, reason = trimmed) }
    }

    private suspend fun <T> online(block: suspend () -> T): AppResult<T> = try {
        if (!networkMonitor.isOnline.first()) {
            AppResult.Error(AppError.Offline)
        } else {
            AppResult.Success(block())
        }
    } catch (e: Throwable) {
        if (e is CancellationException) throw e
        AppResult.Error(e.toAppError())
    }
}

internal fun ReviewItemDto.toDomain(): ReviewItem = ReviewItem(
    id = id,
    userId = userId,
    kind = when (kind) {
        "phone" -> VerificationKind.PHONE
        "cnic" -> VerificationKind.CNIC
        "licence" -> VerificationKind.LICENCE
        else -> VerificationKind.VEHICLE
    },
    documentPaths = documentPaths,
    submittedAt = submittedAt,
    memberName = displayName.ifBlank { "Member" },
    memberSince = memberSince,
    cnicVerified = cnicVerified,
    licenceVerified = licenceVerified,
    vehicle = if (vehicleMakeModel != null) {
        ReviewVehicle(
            makeModel = vehicleMakeModel,
            color = vehicleColor.orEmpty(),
            registrationNumber = vehicleRegistration.orEmpty(),
            seats = vehicleSeats ?: 0,
        )
    } else null,
)
