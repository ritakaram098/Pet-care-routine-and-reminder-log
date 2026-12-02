package com.example.petcare.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_records WHERE petId = :petId ORDER BY date ASC, id ASC")
    fun getWeightRecordsForPet(petId: Long): Flow<List<WeightRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightRecord(record: WeightRecord): Long

    @Delete
    suspend fun deleteWeightRecord(record: WeightRecord)

    @Query("DELETE FROM weight_records WHERE petId = :petId")
    suspend fun deleteWeightRecordsForPet(petId: Long)
}
