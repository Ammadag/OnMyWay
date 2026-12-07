package org.onmyway.project.feature.my_rides.presentation

import org.onmyway.project.core.designsystem.components.AvatarTone
import org.onmyway.project.core.designsystem.components.PillTone

enum class PostSyncUi { Synced, Pending, Failed, Conflict }

data class MyPostUi(
    val id: String,
    val isOffer: Boolean,
    val title: String,
    val scheduleLine: String,
    val detailLine: String,
    val isPaused: Boolean,
    val sync: PostSyncUi,
)

data class ActiveOfferUi(
    val overline: String,
    val title: String,
    val totalSeats: Int,
    val takenSeats: Int,
    val seatsLine: String,
)

data class SeatRequestUi(
    val id: String,
    val initials: String,
    val tone: AvatarTone,
    val title: String,
    val subtitle: String,
    val message: String?,
    val warning: String?,
    val canApprove: Boolean,
)

data class OutgoingRequestUi(
    val id: String,
    val title: String,
    val subtitle: String,
    val statusText: String,
    val statusTone: PillTone,
    val canCancel: Boolean,
    val roomId: String?,
)

data class BookingUi(
    val id: String,
    val title: String,
    val subtitle: String,
    val roomId: String?,
    val canCancel: Boolean,
    /** The other member deleted their account: no chat, no cancel; lost items go through support. */
    val otherDeleted: Boolean = false,
)

/** "Left something behind?" form for one booking. */
data class LostItemUi(
    val bookingId: String,
    val text: String = "",
    val sending: Boolean = false,
) {
    val canSend: Boolean get() = text.isNotBlank() && text.length <= LOST_ITEM_MAX && !sending

    companion object {
        const val LOST_ITEM_MAX = 1000
    }
}

data class MyRidesUiState(
    val activeOffer: ActiveOfferUi? = null,
    val myPosts: List<MyPostUi> = emptyList(),
    val requests: List<SeatRequestUi> = emptyList(),
    val outgoing: List<OutgoingRequestUi> = emptyList(),
    val bookings: List<BookingUi> = emptyList(),
    val confirmDeleteId: String? = null,
    val confirmCancelBookingId: String? = null,
    val lostItem: LostItemUi? = null,
    val busyIds: Set<String> = emptySet(),
    val message: String? = null,
)
