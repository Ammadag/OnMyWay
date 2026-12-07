package org.onmyway.project.core.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.onmyway.project.data.local.dao.AreaDao
import org.onmyway.project.data.local.dao.BookingDao
import org.onmyway.project.data.local.dao.ChatDao
import org.onmyway.project.data.local.dao.FeedDao
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.local.dao.SeatRequestDao
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.AreaEntity
import org.onmyway.project.data.local.entity.BookingEntity
import org.onmyway.project.data.local.entity.ChatMessageEntity
import org.onmyway.project.data.local.entity.ChatRoomEntity
import org.onmyway.project.data.local.entity.FeedPostEntity
import org.onmyway.project.data.local.entity.FeedQueryEntity
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity
import org.onmyway.project.data.local.entity.ProfileEntity
import org.onmyway.project.data.local.entity.SeatRequestEntity
import org.onmyway.project.data.local.entity.SyncOutboxEntity

@Database(
    entities = [
        MyCommutePostEntity::class,
        MyRideOfferDetailsEntity::class,
        MyRideRequestDetailsEntity::class,
        FeedPostEntity::class,
        FeedQueryEntity::class,
        ProfileEntity::class,
        SyncOutboxEntity::class,
        AreaEntity::class,
        SeatRequestEntity::class,
        BookingEntity::class,
        ChatRoomEntity::class,
        ChatMessageEntity::class,
    ],
    version = 6,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6), // bookings / seat_requests.otherDeleted
    ]
)
@TypeConverters(RoomTypeConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun myCommutePostDao(): MyCommutePostDao
    abstract fun feedDao(): FeedDao
    abstract fun profileDao(): ProfileDao
    abstract fun syncOutboxDao(): SyncOutboxDao
    abstract fun areaDao(): AreaDao
    abstract fun seatRequestDao(): SeatRequestDao
    abstract fun bookingDao(): BookingDao
    abstract fun chatDao(): ChatDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
