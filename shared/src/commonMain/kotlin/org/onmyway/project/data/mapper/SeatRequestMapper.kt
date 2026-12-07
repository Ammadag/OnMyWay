package org.onmyway.project.data.mapper

import kotlinx.datetime.LocalTime
import org.onmyway.project.core.database.RoomTypeConverters
import org.onmyway.project.data.local.entity.SeatRequestEntity
import org.onmyway.project.data.remote.SeatRequestDto
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.RouteSummary
import org.onmyway.project.domain.model.SeatRequest
import org.onmyway.project.domain.model.SeatRequestStatus

fun SeatRequestDto.toEntity(): SeatRequestEntity {
    val converters = RoomTypeConverters()
    val statusEnum = try {
        SeatRequestStatus.valueOf(status.uppercase())
    } catch (_: Exception) {
        SeatRequestStatus.PENDING
    }
    val typeEnum = try {
        CommutePostType.valueOf(postType.uppercase())
    } catch (_: Exception) {
        CommutePostType.RIDE_OFFER
    }

    return SeatRequestEntity(
        id = requestId,
        postId = postId,
        seats = seats,
        message = message,
        status = statusEnum,
        isIncoming = isIncoming,
        otherUserId = otherUserId,
        otherDisplayName = otherDisplayName,
        otherAvatarUrl = otherAvatarUrl,
        otherVerified = otherVerified,
        otherDeleted = otherDeleted,
        postType = typeEnum,
        pickupTitle = approxPickupTitle,
        dropOffTitle = approxDropOffTitle,
        departureFrom = LocalTime.parse(departureFrom.take(5)),
        departureTo = LocalTime.parse(departureTo.take(5)),
        commuteDays = converters.maskToDays(commuteDays),
        bookingId = bookingId,
        roomId = roomId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun SeatRequestEntity.toDomain(): SeatRequest = SeatRequest(
    id = id,
    postId = postId,
    seats = seats,
    message = message,
    status = status,
    isIncoming = isIncoming,
    otherMember = OwnerSummary(
        id = otherUserId,
        displayName = otherDisplayName,
        avatarUrl = otherAvatarUrl,
        verified = otherVerified,
        deleted = otherDeleted,
    ),
    route = RouteSummary(
        type = postType,
        pickupTitle = pickupTitle,
        dropOffTitle = dropOffTitle,
        schedule = CommuteSchedule(
            departureFrom = departureFrom,
            departureTo = departureTo,
            days = commuteDays,
            timeZoneId = "Asia/Karachi",
        )
    ),
    bookingId = bookingId,
    roomId = roomId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
