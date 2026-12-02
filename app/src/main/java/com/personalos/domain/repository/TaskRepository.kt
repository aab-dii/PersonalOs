package com.personalos.domain.repository

import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    suspend fun upsert(task: Task)

    suspend fun getById(id: String): Task?

    fun observeActiveTasks(): Flow<List<Task>>

    fun observeAllTasks(): Flow<List<Task>>

    fun observeTaskWithTimeBlocks(taskId: String): Flow<TaskWithTimeBlocks?>

    fun observeActiveTasksWithTimeBlocks(): Flow<List<TaskWithTimeBlocks>>

    suspend fun updateStatus(
        id: String,
        targetStatus: TaskStatus,
        nowMillis: Long,
    ): Task

    suspend fun archiveTask(
        id: String,
        nowMillis: Long,
    ): Task

    suspend fun scheduleTimeBlockForTask(
        taskId: String,
        timeBlock: TimeBlock,
        inheritLifeDomainIfUnspecified: Boolean = true,
    ): TimeBlock
}
