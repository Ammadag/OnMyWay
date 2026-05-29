package org.onmyway.project.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.onmyway.project.data.local.CommutePostEntity
import org.onmyway.project.data.local.ProfileEntity
import org.onmyway.project.data.local.RideOfferDetailsEntity
import org.onmyway.project.data.local.RideRequestDetailsEntity
import org.onmyway.project.data.local.SyncOutboxEntity

@Database(
    entities = [
        SyncOutboxEntity::class,
        ProfileEntity::class,
        CommutePostEntity::class,
        RideOfferDetailsEntity::class,
        RideRequestDetailsEntity::class
    ],
    version = 1
)
@TypeConverters(RoomTypeConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    // DAOs will be added here
}

// Room KMP requires an expect/actual for the database constructor if using @ConstructedBy
// But for simple cases we can just use the builder.
// Actually, the new Room KMP docs suggest @ConstructedBy for better performance/compatibility.

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
