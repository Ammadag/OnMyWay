package org.onmyway.project.core.database

import androidx.room.AutoMigration
import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.TypeConverters
import org.onmyway.project.data.local.dao.FeedDao
import org.onmyway.project.data.local.dao.MyCommutePostDao
import org.onmyway.project.data.local.dao.ProfileDao
import org.onmyway.project.data.local.dao.SyncOutboxDao
import org.onmyway.project.data.local.entity.FeedPostEntity
import org.onmyway.project.data.local.entity.FeedQueryEntity
import org.onmyway.project.data.local.entity.MyCommutePostEntity
import org.onmyway.project.data.local.entity.MyRideOfferDetailsEntity
import org.onmyway.project.data.local.entity.MyRideRequestDetailsEntity
import org.onmyway.project.data.local.entity.ProfileEntity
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
    ],
    version = 2,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ]
)
@TypeConverters(RoomTypeConverters::class)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun myCommutePostDao(): MyCommutePostDao
    abstract fun feedDao(): FeedDao
    abstract fun profileDao(): ProfileDao
    abstract fun syncOutboxDao(): SyncOutboxDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}
