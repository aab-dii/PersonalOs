package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.repository.TimeBlockRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TimeBlockRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val timeBlockDao: TimeBlockDao,
) : TimeBlockRepository {
    override suspend fun upsert(timeBlock: TimeBlock) {
        timeBlockDao.upsert(timeBlock.toEntity())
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
        val current = timeBlockDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("TimeBlock not found: $id")

        val updated = when (targetStatus) {
            TimeBlockStatus.COMPLETED -> current.markCompleted(nowMillis)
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
        }

        if (updated != current) {
            timeBlockDao.upsert(updated.toEntity())
        }
        updated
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

    override suspend fun deleteById(id: String) {
        timeBlockDao.deleteById(id)
    }
}
