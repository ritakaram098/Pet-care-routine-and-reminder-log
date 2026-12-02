package com.example.petcare.network

import com.google.gson.annotations.SerializedName

data class BreedDto(
    @SerializedName("id") val id: Any?,
    @SerializedName("name") val name: String?,
    @SerializedName("temperament") val temperament: String?,
    @SerializedName("life_span") val lifeSpan: String?,
    @SerializedName("weight") val weight: WeightDto?,
    @SerializedName("image") val image: ImageDto?
)

data class WeightDto(
    @SerializedName("metric") val metric: String?,
    @SerializedName("imperial") val imperial: String?
)

data class ImageDto(
    @SerializedName("url") val url: String?
)
