package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SymptomLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SymptomLogDao {
    @Query("SELECT * FROM symptom_logs ORDER BY timestamp DESC")
    fun getAllSymptoms(): Flow<List<SymptomLog>>

    @Query("SELECT * FROM symptom_logs WHERE dateString = :dateString ORDER BY timestamp DESC")
    fun getSymptomsForDate(dateString: String): Flow<List<SymptomLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSymptom(log: SymptomLog): Long

    @Query("DELETE FROM symptom_logs WHERE id = :id")
    suspend fun deleteSymptomById(id: Long)
}
