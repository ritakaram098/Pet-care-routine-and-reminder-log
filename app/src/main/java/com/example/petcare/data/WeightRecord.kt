package com.example.petcare.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weight_records")
data class WeightRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val petId: Long,
    val date: String, // e.g. "2026-03-01"
    val value: Double, // e.g. 12.5
    val unit: String = "kg", // "kg" or "lb"
    val createdAt: Long = System.currentTimeMillis()
)
