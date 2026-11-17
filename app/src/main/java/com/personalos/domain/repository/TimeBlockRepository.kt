package com.personalos.domain.repository

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import kotlinx.coroutines.flow.Flow

interface TimeBlockRepository {
    suspend fun upsert(timeBlock: TimeBlock)

    suspend fun getById(id: String): TimeBlock?

    fun observeById(id: String): Flow<TimeBlock?>

    fun observeByDate(date: String): Flow<List<TimeBlock>>

    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<TimeBlock>>

    fun observeByTaskId(taskId: String): Flow<List<TimeBlock>>

    suspend fun updateStatus(
        id: String,
        targetStatus: TimeBlockStatus,
        nowMillis: Long,
    ): TimeBlock

    suspend fun completeTimeBlock(
        id: String,
        nowMillis: Long,
    ): ActualActivity

    suspend fun reschedule(
        id: String,
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
        newZoneId: String,
        nowMillis: Long,
    ): TimeBlock

    suspend fun deleteById(id: String)
}
