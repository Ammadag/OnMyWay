package org.onmyway.project.data.mapper

import kotlinx.datetime.LocalTime
import org.onmyway.project.core.database.RoomTypeConverters
import org.onmyway.project.data.local.entity.BookingEntity
import org.onmyway.project.data.remote.BookingDto
import org.onmyway.project.domain.model.Booking
import org.onmyway.project.domain.model.BookingStatus
import org.onmyway.project.domain.model.CommutePostType
import org.onmyway.project.domain.model.CommuteSchedule
import org.onmyway.project.domain.model.OwnerSummary
import org.onmyway.project.domain.model.RouteSummary

fun BookingDto.toEntity(): BookingEntity {
    val converters = RoomTypeConverters()
    val statusEnum = try {
        BookingStatus.valueOf(status.uppercase())
    } catch (_: Exception) {
        BookingStatus.CONFIRMED
    }

    return BookingEntity(
        id = bookingId,
        seatRequestId = seatRequestId,
        postId = postId,
        seats = seats,
        status = statusEnum,
        isHost = isHost,
        otherUserId = otherUserId,
        otherDisplayName = otherDisplayName,
        otherAvatarUrl = otherAvatarUrl,
        otherVerified = otherVerified,
        otherDeleted = otherDeleted,
        pickupTitle = approxPickupTitle,
        dropOffTitle = approxDropOffTitle,
        departureFrom = LocalTime.parse(departureFrom.take(5)),
        departureTo = LocalTime.parse(departureTo.take(5)),
        commuteDays = converters.maskToDays(commuteDays),
        timeZoneId = timeZoneId,
        vehicleMakeModel = vehicleMakeModel,
        vehicleColor = vehicleColor,
        roomId = roomId,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun BookingEntity.toDomain(): Booking = Booking(
    id = id,
    seatRequestId = seatRequestId,
    postId = postId,
    seats = seats,
    status = status,
    isHost = isHost,
    otherMember = OwnerSummary(
        id = otherUserId,
        displayName = otherDisplayName,
        avatarUrl = otherAvatarUrl,
        verified = otherVerified,
        deleted = otherDeleted,
    ),
    route = RouteSummary(
        type = CommutePostType.RIDE_OFFER,
        pickupTitle = pickupTitle,
        dropOffTitle = dropOffTitle,
        schedule = CommuteSchedule(
            departureFrom = departureFrom,
            departureTo = departureTo,
            days = commuteDays,
            timeZoneId = timeZoneId,
        ),
    ),
    vehicleMakeModel = vehicleMakeModel,
    vehicleColor = vehicleColor,
    roomId = roomId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
