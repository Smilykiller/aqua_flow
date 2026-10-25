package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class BeverageType(val displayName: String, val hydrationFactor: Float) {
    WATER("Water", 1.0f),
    INFUSED_WATER("Infused Water", 1.0f),
    HERBAL_TEA("Herbal Tea", 0.95f),
    ELECTROLYTE("Electrolytes", 1.05f),
    COCONUT_WATER("Coconut Water", 1.0f),
    MILK("Milk", 0.9f),
    JUICE("Fresh Juice", 0.85f)
}

@Entity(tableName = "water_logs")
data class WaterLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val amountMl: Int,
    val beverageType: BeverageType = BeverageType.WATER,
    val timestamp: Long = System.currentTimeMillis(),
    val dateString: String // YYYY-MM-DD for fast grouping & daily queries
)
