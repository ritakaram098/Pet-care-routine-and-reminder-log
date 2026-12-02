package com.example.petcare.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PetDao {
    @Query("SELECT * FROM pets ORDER BY id DESC")
    fun getAllPets(): Flow<List<Pet>>

    @Query("SELECT * FROM pets WHERE id = :petId")
    suspend fun getPetById(petId: Long): Pet?

    @Query("SELECT * FROM pets WHERE id = :petId")
    fun getPetByIdFlow(petId: Long): Flow<Pet?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPet(pet: Pet): Long

    @Delete
    suspend fun deletePet(pet: Pet)

    @Query("DELETE FROM care_tasks WHERE petId = :petId")
    suspend fun deleteAllTasksForPet(petId: Long)

    @Query("DELETE FROM care_history WHERE petId = :petId")
    suspend fun deleteHistoryForPet(petId: Long)

    @Query("DELETE FROM weight_records WHERE petId = :petId")
    suspend fun deleteWeightRecordsForPet(petId: Long)

    @Query("DELETE FROM vaccinations WHERE petId = :petId")
    suspend fun deleteVaccinationsForPet(petId: Long)

    @Query("DELETE FROM health_records WHERE petId = :petId")
    suspend fun deleteHealthRecordsForPet(petId: Long)

    @Transaction
    suspend fun deletePetAtomic(petId: Long) {
        val pet = getPetById(petId)
        if (pet != null) {
            deleteAllTasksForPet(petId)
            deleteHistoryForPet(petId)
            deleteWeightRecordsForPet(petId)
            deleteVaccinationsForPet(petId)
            deleteHealthRecordsForPet(petId)
            deletePet(pet)
        }
    }
}
