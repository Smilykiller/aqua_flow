package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.WaterLog
import kotlinx.coroutines.flow.Flow

@Dao
interface WaterLogDao {
    @Query("SELECT * FROM water_logs WHERE dateString = :dateString ORDER BY timestamp DESC")
    fun getLogsForDate(dateString: String): Flow<List<WaterLog>>

    @Query("SELECT * FROM water_logs WHERE dateString = :dateString ORDER BY timestamp DESC")
    suspend fun getLogsForDateSync(dateString: String): List<WaterLog>

    @Query("SELECT * FROM water_logs ORDER BY timestamp DESC LIMIT 300")
    fun getAllRecentLogs(): Flow<List<WaterLog>>

    @Query("SELECT * FROM water_logs WHERE timestamp >= :sinceTimestamp ORDER BY timestamp ASC")
    suspend fun getLogsSince(sinceTimestamp: Long): List<WaterLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WaterLog): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<WaterLog>)

    @Query("SELECT COUNT(*) FROM water_logs")
    suspend fun getCount(): Int

    @Query("SELECT * FROM water_logs WHERE dateString LIKE :yearMonthPrefix || '%' ORDER BY timestamp ASC")
    fun getLogsForMonth(yearMonthPrefix: String): Flow<List<WaterLog>>

    @Query("SELECT * FROM water_logs WHERE dateString LIKE :yearMonthPrefix || '%' ORDER BY timestamp ASC")
    suspend fun getLogsForMonthSync(yearMonthPrefix: String): List<WaterLog>

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM water_logs WHERE dateString = :dateString")
    suspend fun clearLogsForDate(dateString: String)
}
