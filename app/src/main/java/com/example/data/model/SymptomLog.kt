package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "symptom_logs")
data class SymptomLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val symptomName: String,
    val severity: Int, // 1 to 5
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String
)
