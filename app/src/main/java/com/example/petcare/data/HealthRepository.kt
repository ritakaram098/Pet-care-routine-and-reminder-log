package com.example.petcare.data

import kotlinx.coroutines.flow.Flow

class HealthRepository(
    private val vaccinationDao: VaccinationDao,
    private val healthRecordDao: HealthRecordDao
) {
    // Vaccinations
    fun getVaccinationsForPet(petId: Long): Flow<List<Vaccination>> = vaccinationDao.getVaccinationsForPet(petId)
    suspend fun insertVaccination(vaccination: Vaccination): Long = vaccinationDao.insertVaccination(vaccination)
    suspend fun deleteVaccination(vaccination: Vaccination) = vaccinationDao.deleteVaccination(vaccination)
    suspend fun deleteVaccinationsForPet(petId: Long) = vaccinationDao.deleteVaccinationsForPet(petId)

    // Health Records
    fun getHealthRecordsForPet(petId: Long): Flow<List<HealthRecord>> = healthRecordDao.getHealthRecordsForPet(petId)
    suspend fun insertHealthRecord(record: HealthRecord): Long = healthRecordDao.insertHealthRecord(record)
    suspend fun updateHealthRecord(record: HealthRecord) = healthRecordDao.updateHealthRecord(record)
    suspend fun deleteHealthRecord(record: HealthRecord) = healthRecordDao.deleteHealthRecord(record)
    suspend fun deleteHealthRecordsForPet(petId: Long) = healthRecordDao.deleteHealthRecordsForPet(petId)
}
