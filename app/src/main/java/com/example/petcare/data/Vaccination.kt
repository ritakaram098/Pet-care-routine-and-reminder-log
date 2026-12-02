package com.example.petcare.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vaccinations")
data class Vaccination(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val petId: Long,
    val vaccineName: String,
    val dateGiven: String, // e.g. "2026-01-15"
    val nextDueDate: String = "", // e.g. "2027-01-15"
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
