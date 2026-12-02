package com.personalos.domain.repository

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.TimeBlockStatus
import kotlinx.coroutines.flow.Flow

interface TimeBlockRepository {
    suspend fun upsert(timeBlock: TimeBlock)

    suspend fun createSeries(blocks: List<TimeBlock>)

    suspend fun createRecurringSeries(
        series: TimeBlockSeries,
        initialBlocks: List<TimeBlock>,
    )

    suspend fun getSeriesById(seriesId: String): TimeBlockSeries?

    suspend fun ensureRollingSeriesGenerated(
        todayIso: String,
        requestedRangeEndIso: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int

    suspend fun getBySeriesId(seriesId: String): List<TimeBlock>

    suspend fun updateThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        replacementBlocks: List<TimeBlock>,
    )

    suspend fun updateSeriesAndUpcomingPlanned(
        pivotBlock: TimeBlock,
        title: String,
        newPivotDate: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        lifeDomainId: String?,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        nowMillis: Long,
    ): List<TimeBlock>

    suspend fun deleteThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int

    suspend fun deleteAllPlannedInSeries(
        seriesId: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int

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

    suspend fun deleteById(
        id: String,
        nowMillis: Long = System.currentTimeMillis(),
    )
}
