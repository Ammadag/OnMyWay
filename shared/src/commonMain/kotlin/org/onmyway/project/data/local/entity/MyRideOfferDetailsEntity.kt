package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "my_ride_offer_details",
    foreignKeys = [ForeignKey(
        entity = MyCommutePostEntity::class,
        parentColumns = ["id"], childColumns = ["postId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class MyRideOfferDetailsEntity(
    @PrimaryKey val postId: String,
    val vehicleId: String?,
    val totalSeats: Int,
    val availableSeats: Int,
    val fuelShareSuggestionPkr: Long?,
    val pickupRadiusMeters: Int,
    val dropOffRadiusMeters: Int,
    val acAvailable: Boolean,
    val smokingAllowed: Boolean,
)
