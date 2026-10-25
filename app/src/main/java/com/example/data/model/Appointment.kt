package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "appointments")
data class Appointment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val doctorOrClinic: String,
    val dateString: String, // YYYY-MM-DD
    val timeString: String, // HH:MM
    val notes: String = "",
    val isCompleted: Boolean = false
)

data class PendingTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: TaskCategory,
    val timeLabel: String,
    val isDone: Boolean = false
)

enum class TaskCategory {
    HYDRATION,
    WELLNESS,
    APPOINTMENT,
    WEARABLE_SYNC
}
