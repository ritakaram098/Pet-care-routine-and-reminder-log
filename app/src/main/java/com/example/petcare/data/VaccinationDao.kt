package com.example.petcare.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaccinationDao {
    @Query("SELECT * FROM vaccinations WHERE petId = :petId ORDER BY dateGiven DESC, id DESC")
    fun getVaccinationsForPet(petId: Long): Flow<List<Vaccination>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaccination(vaccination: Vaccination): Long

    @Delete
    suspend fun deleteVaccination(vaccination: Vaccination)

    @Query("DELETE FROM vaccinations WHERE petId = :petId")
    suspend fun deleteVaccinationsForPet(petId: Long)
}
