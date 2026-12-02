package com.example.petcare.network

import com.example.petcare.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object NetworkClient {
    private val dogRetrofit = Retrofit.Builder()
        .baseUrl("https://api.thedogapi.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val catRetrofit = Retrofit.Builder()
        .baseUrl("https://api.thecatapi.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val dogApiService: DogApiService = dogRetrofit.create(DogApiService::class.java)
    val catApiService: CatApiService = catRetrofit.create(CatApiService::class.java)

    fun getDogApiKey(): String = BuildConfig.DOG_API_KEY
    fun getCatApiKey(): String = BuildConfig.CAT_API_KEY
}
