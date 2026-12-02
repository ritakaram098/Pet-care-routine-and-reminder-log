package com.example.petcare.data

import com.example.petcare.network.BreedDto
import com.example.petcare.network.NetworkClient

class BreedRepository {
    suspend fun getDogBreeds(): Result<List<BreedDto>> {
        return try {
            val apiKey = NetworkClient.getDogApiKey()
            val breeds = NetworkClient.dogApiService.getDogBreeds(apiKey)
            Result.success(breeds)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCatBreeds(): Result<List<BreedDto>> {
        return try {
            val apiKey = NetworkClient.getCatApiKey()
            val breeds = NetworkClient.catApiService.getCatBreeds(apiKey)
            Result.success(breeds)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
