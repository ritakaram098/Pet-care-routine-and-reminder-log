package com.example.petcare.data

import kotlinx.coroutines.flow.Flow

class WeightRepository(private val weightDao: WeightDao) {
    fun getWeightRecordsForPet(petId: Long): Flow<List<WeightRecord>> = weightDao.getWeightRecordsForPet(petId)

    suspend fun insertWeightRecord(record: WeightRecord): Long = weightDao.insertWeightRecord(record)

    suspend fun deleteWeightRecord(record: WeightRecord) = weightDao.deleteWeightRecord(record)

    suspend fun deleteWeightRecordsForPet(petId: Long) = weightDao.deleteWeightRecordsForPet(petId)
}
