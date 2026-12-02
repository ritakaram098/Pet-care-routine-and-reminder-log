package com.example.petcare.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "health_records")
data class HealthRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val petId: Long,
    val title: String, // e.g. "Vet Checkup", "Dental Cleaning", "Antibiotics Treatment"
    val date: String, // e.g. "2026-02-10"
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
