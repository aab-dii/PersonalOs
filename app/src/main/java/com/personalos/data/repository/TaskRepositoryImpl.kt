package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.ZoneId
import javax.inject.Inject

class TaskRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val taskDao: TaskDao,
    private val timeBlockDao: TimeBlockDao,
) : TaskRepository {
    override suspend fun upsert(task: Task) {
        taskDao.upsert(task.toEntity())
    }

    override suspend fun getById(id: String): Task? = taskDao.getById(id)?.toDomain()

    override fun observeActiveTasks(): Flow<List<Task>> =
        taskDao.observeActiveTasks().map { list -> list.map { it.toDomain() } }

    override fun observeAllTasks(): Flow<List<Task>> =
        taskDao.observeAllTasks().map { list -> list.map { it.toDomain() } }

    override fun observeTaskWithTimeBlocks(taskId: String): Flow<TaskWithTimeBlocks?> =
        combine(
            taskDao.observeById(taskId),
            timeBlockDao.observeByTaskId(taskId),
        ) { taskEntity, blockEntities ->
            taskEntity?.let { entity ->
                TaskWithTimeBlocks(
                    task = entity.toDomain(),
                    timeBlocks = blockEntities.map { it.toDomain() },
                )
            }
        }

    override fun observeActiveTasksWithTimeBlocks(): Flow<List<TaskWithTimeBlocks>> =
        combine(
            taskDao.observeActiveTasks(),
            timeBlockDao.observeLinkedTimeBlocks(),
        ) { taskEntities, blockEntities ->
            val groupedBlocks = blockEntities
                .map { it.toDomain() }
                .groupBy { it.taskId }
            taskEntities.map { taskEntity ->
                val task = taskEntity.toDomain()
                TaskWithTimeBlocks(
                    task = task,
                    timeBlocks = groupedBlocks[task.id].orEmpty(),
                )
            }
        }

    override suspend fun updateStatus(
        id: String,
        targetStatus: TaskStatus,
        nowMillis: Long,
    ): Task = database.withTransaction {
        val current = taskDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("Task not found: $id")
        val updated = current.updateStatus(targetStatus, nowMillis)
        if (updated != current) {
            taskDao.upsert(updated.toEntity())
            if (current.status != TaskStatus.COMPLETED &&
                targetStatus == TaskStatus.COMPLETED &&
                current.recurrencePattern != RecurrencePattern.NONE
            ) {
                val todayIso = DateTimeUtils.toIsoDate(nowMillis, ZoneId.systemDefault())
                current.nextRecurringInstance(
                    newId = IdGenerator.newId(),
                    fallbackBaseIsoDate = todayIso,
                    nowMillis = nowMillis,
                )?.let { nextTask ->
                    taskDao.upsert(nextTask.toEntity())
                }
            }
        }
        updated
    }

    override suspend fun archiveTask(
        id: String,
        nowMillis: Long,
    ): Task = database.withTransaction {
        val current = taskDao.getById(id)?.toDomain()
            ?: throw NoSuchElementException("Task not found: $id")
        val archived = current.archive(nowMillis)
        if (archived != current) {
            taskDao.upsert(archived.toEntity())
        }
        archived
    }

    override suspend fun scheduleTimeBlockForTask(
        taskId: String,
        timeBlock: TimeBlock,
        inheritLifeDomainIfUnspecified: Boolean,
    ): TimeBlock = database.withTransaction {
        val task = taskDao.getById(taskId)?.toDomain()
            ?: throw NoSuchElementException("Task not found: $taskId")
        check(!task.isArchived) { "Cannot schedule TimeBlock for an archived Task" }
        check(task.status != TaskStatus.CANCELLED) {
            "Cannot schedule TimeBlock for a cancelled Task"
        }
        require(timeBlock.taskId == taskId) {
            "TimeBlock taskId (${timeBlock.taskId}) must match target taskId ($taskId)"
        }
        val resolvedBlock = if (inheritLifeDomainIfUnspecified && timeBlock.lifeDomainId == null) {
            timeBlock.copy(lifeDomainId = task.lifeDomainId)
        } else {
            timeBlock
        }
        timeBlockDao.upsert(resolvedBlock.toEntity())
        resolvedBlock
    }
}
