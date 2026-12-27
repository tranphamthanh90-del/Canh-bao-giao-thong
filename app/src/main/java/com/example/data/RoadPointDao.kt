package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadPointDao {
    @Query("SELECT * FROM road_points ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RoadPointEntity>>

    @Query("SELECT COUNT(*) FROM road_points")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(point: RoadPointEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(points: List<RoadPointEntity>)

    @Query("DELETE FROM road_points WHERE id = :id")
    suspend fun deleteById(id: String)
}
