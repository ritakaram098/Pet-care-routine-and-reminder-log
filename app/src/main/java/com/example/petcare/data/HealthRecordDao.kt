package com.example.petcare.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HealthRecordDao {
    @Query("SELECT * FROM health_records WHERE petId = :petId ORDER BY date DESC, id DESC")
    fun getHealthRecordsForPet(petId: Long): Flow<List<HealthRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthRecord(record: HealthRecord): Long

    @Update
    suspend fun updateHealthRecord(record: HealthRecord)

    @Delete
    suspend fun deleteHealthRecord(record: HealthRecord)

    @Query("DELETE FROM health_records WHERE petId = :petId")
    suspend fun deleteHealthRecordsForPet(petId: Long)
}
