package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.dao.TimeBlockSeriesDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.repository.TimeBlockRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

class TimeBlockRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val timeBlockDao: TimeBlockDao,
    private val timeBlockSeriesDao: TimeBlockSeriesDao,
    private val actualActivityDao: ActualActivityDao,
) : TimeBlockRepository {
    private val rollingMutex = Mutex()

    override suspend fun upsert(timeBlock: TimeBlock) {
        timeBlockDao.upsert(timeBlock.toEntity())
    }

    override suspend fun createSeries(blocks: List<TimeBlock>) {
        if (blocks.isEmpty()) return
        database.withTransaction {
            timeBlockDao.insertIgnoreAll(blocks.map { it.toEntity() })
        }
    }

    override suspend fun createRecurringSeries(
        series: TimeBlockSeries,
        initialBlocks: List<TimeBlock>,
    ) {
        rollingMutex.withLock {
            database.withTransaction {
                timeBlockSeriesDao.upsert(series.toEntity())
                if (initialBlocks.isNotEmpty()) {
                    timeBlockDao.insertIgnoreAll(initialBlocks.map { it.toEntity() })
                }
            }
        }
    }

    override suspend fun getSeriesById(seriesId: String): TimeBlockSeries? {
        return timeBlockSeriesDao.getById(seriesId)?.toDomain()
    }

    override suspend fun ensureRollingSeriesGenerated(
        todayIso: String,
        requestedRangeEndIso: String?,
        nowMillis: Long,
    ): Int = rollingMutex.withLock {
        database.withTransaction {
            val activeSeries = timeBlockSeriesDao.getActiveSeries()
            if (activeSeries.isEmpty()) return@withTransaction 0

            val horizonDate = TimeBlockSeriesHelper.computeRollingHorizonDate(
                todayIso = todayIso,
                requestedEndIso = requestedRangeEndIso,
            )
            var totalInserted = 0
            for (entity in activeSeries) {
                val series = entity.toDomain()
                val existingBlocks = timeBlockDao.getBySeriesId(series.id)
                val existingSlots = existingBlocks.mapTo(HashSet()) {
                    it.seriesOccurrenceDate ?: it.date
                }
                val candidateDates = TimeBlockSeriesHelper.expandRollingDates(
                    series = series,
                    fromDate = todayIso,
                    upToDate = horizonDate,
                )
                val missingDates = candidateDates.filter { it !in existingSlots }
                if (missingDates.isNotEmpty()) {
                    val generated = TimeBlockSeriesHelper.buildBlocksForDates(
                        series = series,
                        dates = missingDates,
                        nowMillis = nowMillis,
                    )
                    timeBlockDao.insertIgnoreAll(generated.map { it.toEntity() })
                    totalInserted += generated.size
                }
            }
            totalInserted
        }
    }

    override suspend fun getBySeriesId(seriesId: String): List<TimeBlock> {
        return timeBlockDao.getBySeriesId(seriesId).map { it.toDomain() }
    }

    override suspend fun updateThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        replacementBlocks: List<TimeBlock>,
    ) {
        rollingMutex.withLock {
            database.withTransaction {
                timeBlockDao.deletePlannedBySeriesIdFromDate(
                    seriesId = seriesId,
                    pivotDate = pivotDate,
                )
                if (replacementBlocks.isNotEmpty()) {
                    timeBlockDao.insertIgnoreAll(replacementBlocks.map { it.toEntity() })
                }
            }
        }
    }

    override suspend fun updateSeriesAndUpcomingPlanned(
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
    ): List<TimeBlock> = rollingMutex.withLock {
        database.withTransaction {
            val seriesId = pivotBlock.seriesId ?: error("TimeBlock does not belong to a series")
            val pivotSlotDate = pivotBlock.seriesOccurrenceDate ?: pivotBlock.date

            timeBlockDao.deletePlannedBySeriesIdFromDate(
                seriesId = seriesId,
                pivotDate = pivotSlotDate,
            )

            val existingSeries = timeBlockSeriesDao.getById(seriesId)?.toDomain()
            val normalizedDays = if (recurrence == RecurrencePattern.CUSTOM_DAYS) {
                RecurrencePattern.normalizeRecurrenceDays(recurrenceDays)
            } else {
                null
            }
            val sameCycle = existingSeries != null &&
                existingSeries.recurrencePattern == recurrence &&
                existingSeries.recurrenceDays == normalizedDays &&
                newPivotDate == pivotSlotDate
            val updatedAnchor = if (sameCycle) existingSeries.anchorDate else newPivotDate
            val cleanupFrom = minOf(pivotSlotDate, newPivotDate)
            val updatedExclusions = existingSeries?.excludedDates
                ?.filterTo(sortedSetOf()) { it < cleanupFrom }
                .orEmpty()
            val normalizedTitle = title.trim()
            val normalizedNote = note?.trim()?.ifBlank { null }

            val updatedSeries = TimeBlockSeries(
                id = seriesId,
                title = normalizedTitle,
                startTime = startHm.trim(),
                endTime = endHm.trim(),
                zoneId = pivotBlock.zoneId,
                recurrencePattern = recurrence,
                recurrenceDays = normalizedDays,
                anchorDate = updatedAnchor,
                endDate = null,
                isActive = recurrence != RecurrencePattern.NONE,
                excludedDates = updatedExclusions,
                taskId = taskId,
                lifeDomainId = lifeDomainId,
                note = normalizedNote,
                createdAt = existingSeries?.createdAt ?: nowMillis,
                updatedAt = maxOf(nowMillis, existingSeries?.updatedAt ?: nowMillis),
            )
            if (existingSeries != null || recurrence != RecurrencePattern.NONE) {
                timeBlockSeriesDao.upsert(updatedSeries.toEntity())
            }

            val remainingSlots = timeBlockDao.getBySeriesId(seriesId)
                .mapTo(HashSet()) { it.seriesOccurrenceDate ?: it.date }
            val candidateDates = if (recurrence == RecurrencePattern.NONE) {
                listOf(newPivotDate)
            } else {
                val horizon = TimeBlockSeriesHelper.computeRollingHorizonDate(todayIso = newPivotDate)
                TimeBlockSeriesHelper.expandRollingDates(
                    series = updatedSeries,
                    fromDate = newPivotDate,
                    upToDate = horizon,
                )
            }
            val targetDates = candidateDates.filter { it !in remainingSlots }
            val replacementBlocks = TimeBlockSeriesHelper.buildBlocksForDates(
                series = updatedSeries,
                dates = targetDates,
                nowMillis = nowMillis,
            )
            if (replacementBlocks.isNotEmpty()) {
                timeBlockDao.insertIgnoreAll(replacementBlocks.map { it.toEntity() })
            }
            replacementBlocks
        }
    }

    override suspend fun deleteThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        nowMillis: Long,
    ): Int = rollingMutex.withLock {
        database.withTransaction {
            val deleted = timeBlockDao.deletePlannedBySeriesIdFromDate(
                seriesId = seriesId,
                pivotDate = pivotDate,
            )
            val existingSeries = timeBlockSeriesDao.getById(seriesId)?.toDomain()
            if (existingSeries != null) {
                val candidateEndDate = DateTimeUtils.toIsoDate(
                    DateTimeUtils.parseIsoDate(pivotDate).minusDays(1L),
                )
                val updatedEndDate = if (existingSeries.endDate != null && existingSeries.endDate < candidateEndDate) {
                    existingSeries.endDate
                } else {
                    candidateEndDate
                }
                val stillActive = existingSeries.isActive && updatedEndDate >= existingSeries.anchorDate
                timeBlockSeriesDao.upsert(
                    existingSeries.copy(
                        endDate = updatedEndDate,
                        isActive = stillActive,
                        updatedAt = maxOf(nowMillis, existingSeries.updatedAt),
                    ).toEntity(),
                )
            }
            deleted
        }
    }

    override suspend fun deleteAllPlannedInSeries(
        seriesId: String,
        nowMillis: Long,
    ): Int = rollingMutex.withLock {
        database.withTransaction {
            val deleted = timeBlockDao.deletePlannedBySeriesId(seriesId)
            val existingSeries = timeBlockSeriesDao.getById(seriesId)?.toDomain()
            if (existingSeries != null) {
                timeBlockSeriesDao.upsert(
                    existingSeries.copy(
                        isActive = false,
                        updatedAt = maxOf(nowMillis, existingSeries.updatedAt),
                    ).toEntity(),
                )
            }
            deleted
        }
    }

    override suspend fun getById(id: String): TimeBlock? {
        return timeBlockDao.getById(id)?.toDomain()
    }

    override fun observeById(id: String): Flow<TimeBlock?> {
        return timeBlockDao.observeById(id).map { entity -> entity?.toDomain() }
    }

    override fun observeByDate(date: String): Flow<List<TimeBlock>> {
        return timeBlockDao.observeByDate(date).map { list -> list.map { it.toDomain() } }
    }

    override fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<TimeBlock>> {
        return timeBlockDao.observeByDateRange(startDate, endDate)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun observeByTaskId(taskId: String): Flow<List<TimeBlock>> {
        return timeBlockDao.observeByTaskId(taskId).map { list -> list.map { it.toDomain() } }
    }

    override suspend fun updateStatus(
        id: String,
        targetStatus: TimeBlockStatus,
        nowMillis: Long,
    ): TimeBlock = database.withTransaction {
        if (targetStatus == TimeBlockStatus.COMPLETED) {
            completeBlockInTransaction(id = id, nowMillis = nowMillis).first
        } else {
            val current = timeBlockDao.getById(id)?.toDomain()
                ?: throw NoSuchElementException("TimeBlock not found: $id")

            val updated = when (targetStatus) {
                TimeBlockStatus.SKIPPED -> current.markSkipped(nowMillis)
                TimeBlockStatus.CANCELLED -> current.markCancelled(nowMillis)
                TimeBlockStatus.PLANNED -> {
                    if (current.status == TimeBlockStatus.PLANNED) {
                        current
                    } else {
                        throw IllegalArgumentException(
                            "Use reschedule() to move a TimeBlock back to PLANNED status",
                        )
                    }
                }
                TimeBlockStatus.COMPLETED -> error("Handled above")
            }

            if (updated != current) {
                timeBlockDao.upsert(updated.toEntity())
            }
            updated
        }
    }

    override suspend fun completeTimeBlock(
        id: String,
        nowMillis: Long,
    ): ActualActivity = database.withTransaction {
        completeBlockInTransaction(id = id, nowMillis = nowMillis).second
    }

    private suspend fun completeBlockInTransaction(
        id: String,
        nowMillis: Long,
    ): Pair<TimeBlock, ActualActivity> {
        val current = timeBlockDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("TimeBlock not found: $id")
        val completed = current.markCompleted(nowMillis)
        if (completed != current) {
            timeBlockDao.upsert(completed.toEntity())
        }

        val existingActivity = actualActivityDao.getByTimeBlockId(id)?.toDomain()
        if (existingActivity != null) {
            return completed to existingActivity
        }

        val createdActivity = ActualActivity(
            id = IdGenerator.newId(),
            name = completed.title,
            date = completed.date,
            durationMillis = completed.durationMillis,
            startAt = completed.startAt,
            endAt = completed.endAt,
            zoneId = completed.zoneId,
            category = null,
            note = completed.note,
            timeBlockId = completed.id,
            taskId = completed.taskId,
            lifeDomainId = completed.lifeDomainId,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        actualActivityDao.upsert(createdActivity.toEntity())
        return completed to createdActivity
    }

    override suspend fun reschedule(
        id: String,
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
        newZoneId: String,
        nowMillis: Long,
    ): TimeBlock = database.withTransaction {
        val current = timeBlockDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("TimeBlock not found: $id")

        val updated = current.reschedule(
            newDate = newDate,
            newStartAt = newStartAt,
            newEndAt = newEndAt,
            newZoneId = newZoneId,
            nowMillis = nowMillis,
        )
        timeBlockDao.upsert(updated.toEntity())
        updated
    }

    override suspend fun deleteById(
        id: String,
        nowMillis: Long,
    ) {
        rollingMutex.withLock {
            database.withTransaction {
                val existing = timeBlockDao.getById(id)?.toDomain()
                timeBlockDao.deleteById(id)
                val seriesId = existing?.seriesId
                if (seriesId != null) {
                    val series = timeBlockSeriesDao.getById(seriesId)?.toDomain()
                    if (series != null) {
                        val slotDate = existing.seriesOccurrenceDate ?: existing.date
                        timeBlockSeriesDao.upsert(
                            series.copy(
                                excludedDates = series.excludedDates + slotDate,
                                updatedAt = maxOf(nowMillis, series.updatedAt),
                            ).toEntity(),
                        )
                    }
                }
            }
        }
    }
}
