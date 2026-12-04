package org.onmyway.project.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import org.onmyway.project.data.local.entity.AreaEntity

@Dao
interface AreaDao {
    @Query("SELECT * FROM areas ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<AreaEntity>>

    @Upsert
    suspend fun upsertAll(areas: List<AreaEntity>)

    @Query("DELETE FROM areas WHERE id NOT IN (:ids)")
    suspend fun deleteNotIn(ids: List<String>)
}
