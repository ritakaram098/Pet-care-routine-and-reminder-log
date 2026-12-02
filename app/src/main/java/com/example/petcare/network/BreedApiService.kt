package com.example.petcare.network

import retrofit2.http.GET
import retrofit2.http.Header

interface DogApiService {
    @GET("v1/breeds")
    suspend fun getDogBreeds(
        @Header("x-api-key") apiKey: String = ""
    ): List<BreedDto>
}

interface CatApiService {
    @GET("v1/breeds")
    suspend fun getCatBreeds(
        @Header("x-api-key") apiKey: String = ""
    ): List<BreedDto>
}
