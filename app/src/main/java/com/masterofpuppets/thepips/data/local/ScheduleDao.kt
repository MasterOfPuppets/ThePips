package com.masterofpuppets.thepips.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ScheduleWithPip(
    @Embedded val schedule: ScheduleEntity,
    @Relation(
        parentColumn = "pipId",
        entityColumn = "id"
    )
    val pip: PipEntity
)

@Dao
interface ScheduleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSchedule(schedule: ScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: ScheduleEntity): Int

    @Delete
    suspend fun deleteSchedule(schedule: ScheduleEntity): Int

    // Retrieves all schedules and their respective Pips atomically.
    @Transaction
    @Query("SELECT * FROM schedules_table ORDER BY id ASC")
    fun getAllSchedulesWithPips(): Flow<List<ScheduleWithPip>>

    @Query("SELECT * FROM schedules_table WHERE pipId = :pipId ORDER BY id ASC")
    fun getSchedulesForPip(pipId: Long): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules_table WHERE id = :scheduleId")
    suspend fun getScheduleById(scheduleId: Long): ScheduleEntity?
}