package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.onmyway.project.data.local.entity.SeatRequestEntity

@Dao
interface SeatRequestDao {
    @Query("SELECT * FROM seat_requests WHERE isIncoming = 1 ORDER BY CASE status WHEN 'PENDING' THEN 0 ELSE 1 END, createdAt DESC")
    fun observeIncoming(): Flow<List<SeatRequestEntity>>

    @Query("SELECT * FROM seat_requests WHERE isIncoming = 0 ORDER BY createdAt DESC")
    fun observeOutgoing(): Flow<List<SeatRequestEntity>>

    @Query("SELECT * FROM seat_requests WHERE isIncoming = 0 AND postId = :postId ORDER BY createdAt DESC LIMIT 1")
    fun observeLatestOutgoingFor(postId: String): Flow<SeatRequestEntity?>

    @Upsert
    suspend fun upsertAll(list: List<SeatRequestEntity>)

    @Query("DELETE FROM seat_requests")
    suspend fun deleteAll()
}
