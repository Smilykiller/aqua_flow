package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CustomContainer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomContainerDao {
    @Query("SELECT * FROM custom_containers ORDER BY capacityMl ASC")
    fun getAllContainers(): Flow<List<CustomContainer>>

    @Query("SELECT * FROM custom_containers ORDER BY capacityMl ASC")
    suspend fun getAllContainersSync(): List<CustomContainer>

    @Query("SELECT COUNT(*) FROM custom_containers")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContainer(container: CustomContainer): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(containers: List<CustomContainer>)

    @Update
    suspend fun updateContainer(container: CustomContainer)

    @Query("DELETE FROM custom_containers WHERE id = :id")
    suspend fun deleteContainerById(id: Long)
}
