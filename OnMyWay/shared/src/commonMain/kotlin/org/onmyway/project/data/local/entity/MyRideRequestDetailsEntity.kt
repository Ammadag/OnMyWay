package org.onmyway.project.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalTime

@Entity(
    tableName = "my_ride_request_details",
    foreignKeys = [ForeignKey(
        entity = MyCommutePostEntity::class,
        parentColumns = ["id"], childColumns = ["postId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class MyRideRequestDetailsEntity(
    @PrimaryKey val postId: String,
    val seatsNeeded: Int,
    val budgetMinPkr: Long?,
    val budgetMaxPkr: Long?,
    val latestArrival: LocalTime?,
    val canWalkToPickup: Boolean,
)
