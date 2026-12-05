package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.onmyway.project.data.local.entity.BookingEntity

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookingEntity>>

    @Upsert
    suspend fun upsertAll(list: List<BookingEntity>)

    @Query("DELETE FROM bookings")
    suspend fun deleteAll()
}
