package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ActivityLevel
import com.example.data.model.BeverageType
import com.example.data.model.Trimester

class Converters {
    @TypeConverter
    fun fromActivityLevel(value: ActivityLevel?): String {
        return value?.name ?: ActivityLevel.MODERATE.name
    }

    @TypeConverter
    fun toActivityLevel(value: String?): ActivityLevel {
        return try {
            if (value != null) ActivityLevel.valueOf(value) else ActivityLevel.MODERATE
        } catch (_: Exception) {
            ActivityLevel.MODERATE
        }
    }

    @TypeConverter
    fun fromTrimester(value: Trimester?): String {
        return value?.name ?: Trimester.FIRST.name
    }

    @TypeConverter
    fun toTrimester(value: String?): Trimester {
        return try {
            if (value != null) Trimester.valueOf(value) else Trimester.FIRST
        } catch (_: Exception) {
            Trimester.FIRST
        }
    }

    @TypeConverter
    fun fromBeverageType(value: BeverageType?): String {
        return value?.name ?: BeverageType.WATER.name
    }

    @TypeConverter
    fun toBeverageType(value: String?): BeverageType {
        return try {
            if (value != null) BeverageType.valueOf(value) else BeverageType.WATER
        } catch (_: Exception) {
            BeverageType.WATER
        }
    }
}
