package com.example.petcare.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.example.petcare.data.AppDatabase
import com.example.petcare.data.BreedRepository
import com.example.petcare.data.CareTaskRepository
import com.example.petcare.data.HealthRecord
import com.example.petcare.data.HealthRepository
import com.example.petcare.data.Pet
import com.example.petcare.data.PetRepository
import com.example.petcare.data.Vaccination
import com.example.petcare.data.WeightRecord
import com.example.petcare.data.WeightRepository
import com.example.petcare.network.BreedDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BreedUiState {
    object Idle : BreedUiState
    object Loading : BreedUiState
    data class Success(val allBreeds: List<BreedDto>, val filteredBreeds: List<BreedDto>) : BreedUiState
    data class Error(val message: String) : BreedUiState
}

class PetViewModel(application: Application) : AndroidViewModel(application) {
    private val petRepository: PetRepository
    private val careTaskRepository: CareTaskRepository
    private val weightRepository: WeightRepository
    private val healthRepository: HealthRepository
    private val breedRepository: BreedRepository = BreedRepository()

    init {
        val db = AppDatabase.getDatabase(application)
        petRepository = PetRepository(db.petDao())
        careTaskRepository = CareTaskRepository(db.careTaskDao())
        weightRepository = WeightRepository(db.weightDao())
        healthRepository = HealthRepository(db.vaccinationDao(), db.healthRecordDao())
    }

    val pets: StateFlow<List<Pet>> = petRepository.allPets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _breedUiState = MutableStateFlow<BreedUiState>(BreedUiState.Idle)
    val breedUiState: StateFlow<BreedUiState> = _breedUiState

    fun getPetByIdFlow(petId: Long): Flow<Pet?> {
        return petRepository.getPetByIdFlow(petId)
    }

    suspend fun getPetById(petId: Long): Pet? {
        return petRepository.getPetById(petId)
    }

    fun savePet(
        id: Long = 0L,
        name: String,
        type: String,
        breed: String,
        sex: String,
        birthDate: String,
        weight: String = "",
        notes: String = "",
        photoUri: String = "",
        breedTemperament: String = "",
        breedLifespan: String = "",
        breedWeightRange: String = "",
        breedImageUrl: String = "",
        onSuccess: () -> Unit
    ) {
        if (name.isBlank() || type.isBlank() || birthDate.isBlank()) return

        viewModelScope.launch {
            val pet = Pet(
                id = id,
                name = name.trim(),
                type = type.trim(),
                breed = breed.trim().ifBlank { "Mixed / Unknown" },
                sex = sex.trim(),
                birthDate = birthDate.trim(),
                weight = weight.trim(),
                notes = notes.trim(),
                photoUri = photoUri.trim(),
                breedTemperament = breedTemperament.trim(),
                breedLifespan = breedLifespan.trim(),
                breedWeightRange = breedWeightRange.trim(),
                breedImageUrl = breedImageUrl.trim()
            )
            petRepository.insert(pet)
            onSuccess()
        }
    }

    fun addPet(
        name: String,
        type: String,
        breed: String,
        sex: String,
        birthDate: String,
        weight: String,
        notes: String,
        photoUri: String,
        onSuccess: () -> Unit
    ) {
        savePet(
            id = 0L,
            name = name,
            type = type,
            breed = breed,
            sex = sex,
            birthDate = birthDate,
            weight = weight,
            notes = notes,
            photoUri = photoUri,
            onSuccess = onSuccess
        )
    }

    fun deletePetAtomic(pet: Pet, context: Context, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                // Cancel scheduled WorkManager reminders for this pet's tasks
                val tasks = careTaskRepository.getTasksForPet(pet.id).first()
                val workManager = WorkManager.getInstance(context)
                tasks.forEach { task ->
                    workManager.cancelUniqueWork("task_reminder_${task.id}")
                }

                // Delete pet, care tasks, care history, weight records, vaccinations, and health records in one Room transaction
                petRepository.deletePetAtomic(pet.id)
                onSuccess()
            } catch (e: Exception) {
                Log.e("PetViewModel", "Error in atomic pet deletion", e)
            }
        }
    }

    fun deletePet(pet: Pet) {
        deletePetAtomic(pet, getApplication())
    }

    // --- Breed API Lookup ---
    fun loadBreeds(animalType: String) {
        if (animalType.equals("Dog", ignoreCase = true)) {
            fetchDogBreeds()
        } else if (animalType.equals("Cat", ignoreCase = true)) {
            fetchCatBreeds()
        } else {
            _breedUiState.value = BreedUiState.Idle
        }
    }

    fun filterBreeds(query: String) {
        val currentState = _breedUiState.value
        if (currentState is BreedUiState.Success) {
            val filtered = if (query.isBlank()) {
                currentState.allBreeds
            } else {
                currentState.allBreeds.filter {
                    it.name?.contains(query, ignoreCase = true) == true
                }
            }
            _breedUiState.value = currentState.copy(filteredBreeds = filtered)
        }
    }

    fun fetchDogBreeds() {
        viewModelScope.launch {
            _breedUiState.value = BreedUiState.Loading
            val result = breedRepository.getDogBreeds()
            result.onSuccess { breeds ->
                _breedUiState.value = BreedUiState.Success(allBreeds = breeds, filteredBreeds = breeds)
            }.onFailure { error ->
                _breedUiState.value = BreedUiState.Error(
                    error.localizedMessage ?: "Failed to load dog breeds. You can enter a breed manually."
                )
            }
        }
    }

    fun fetchCatBreeds() {
        viewModelScope.launch {
            _breedUiState.value = BreedUiState.Loading
            val result = breedRepository.getCatBreeds()
            result.onSuccess { breeds ->
                _breedUiState.value = BreedUiState.Success(allBreeds = breeds, filteredBreeds = breeds)
            }.onFailure { error ->
                _breedUiState.value = BreedUiState.Error(
                    error.localizedMessage ?: "Failed to load cat breeds. You can enter a breed manually."
                )
            }
        }
    }

    // --- Weight Records ---
    fun getWeightRecords(petId: Long): Flow<List<WeightRecord>> {
        return weightRepository.getWeightRecordsForPet(petId)
    }

    fun addWeightRecord(
        petId: Long,
        date: String,
        valueStr: String,
        unit: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val valDouble = valueStr.toDoubleOrNull()
        if (date.isBlank()) {
            onError("Please select a date.")
            return
        }
        if (valDouble == null || !valDouble.isFinite() || valDouble <= 0.0) {
            onError("Please enter a positive, finite numeric weight value.")
            return
        }

        viewModelScope.launch {
            try {
                val record = WeightRecord(
                    petId = petId,
                    date = date.trim(),
                    value = valDouble,
                    unit = unit.trim().ifBlank { "kg" }
                )
                weightRepository.insertWeightRecord(record)
                onSuccess()
            } catch (e: Exception) {
                onError("Failed to add weight record: ${e.localizedMessage}")
            }
        }
    }

    fun deleteWeightRecord(record: WeightRecord) {
        viewModelScope.launch {
            weightRepository.deleteWeightRecord(record)
        }
    }

    // --- Vaccinations ---
    fun getVaccinations(petId: Long): Flow<List<Vaccination>> {
        return healthRepository.getVaccinationsForPet(petId)
    }

    fun addVaccination(
        petId: Long,
        vaccineName: String,
        dateGiven: String,
        nextDueDate: String = "",
        notes: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (vaccineName.isBlank() || dateGiven.isBlank()) return
        viewModelScope.launch {
            val vaccination = Vaccination(
                petId = petId,
                vaccineName = vaccineName.trim(),
                dateGiven = dateGiven.trim(),
                nextDueDate = nextDueDate.trim(),
                notes = notes.trim()
            )
            healthRepository.insertVaccination(vaccination)
            onSuccess()
        }
    }

    fun deleteVaccination(vaccination: Vaccination) {
        viewModelScope.launch {
            healthRepository.deleteVaccination(vaccination)
        }
    }

    // --- Health Records ---
    fun getHealthRecords(petId: Long): Flow<List<HealthRecord>> {
        return healthRepository.getHealthRecordsForPet(petId)
    }

    fun saveHealthRecord(
        id: Long = 0L,
        petId: Long,
        title: String,
        date: String,
        details: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (title.isBlank() || date.isBlank()) return
        viewModelScope.launch {
            val record = HealthRecord(
                id = id,
                petId = petId,
                title = title.trim(),
                date = date.trim(),
                details = details.trim()
            )
            if (id > 0L) {
                healthRepository.updateHealthRecord(record)
            } else {
                healthRepository.insertHealthRecord(record)
            }
            onSuccess()
        }
    }

    fun deleteHealthRecord(record: HealthRecord) {
        viewModelScope.launch {
            healthRepository.deleteHealthRecord(record)
        }
    }
}
