package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "custom_containers")
data class CustomContainer(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val capacityMl: Int,
    val iconType: String = "BOTTLE", // GLASS, MUG, BOTTLE, FLASK, TUMBLER
    val isDefault: Boolean = false
)
