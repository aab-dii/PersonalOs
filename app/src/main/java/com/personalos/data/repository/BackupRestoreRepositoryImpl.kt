package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.TimeProvider
import com.personalos.data.backup.BackupJsonCodec
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.backup.RestoreExecutionResult
import com.personalos.domain.repository.BackupRestoreRepository
import javax.inject.Inject

class BackupRestoreRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val appMetadataDao: AppMetadataDao,
    private val taskDao: TaskDao,
    private val timeBlockDao: TimeBlockDao,
    private val eventDao: EventDao,
    private val actualActivityDao: ActualActivityDao,
    private val habitDao: HabitDao,
    private val backupJsonCodec: BackupJsonCodec,
    private val timeProvider: TimeProvider,
) : BackupRestoreRepository {

    override suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            exportedAt = timeProvider.nowMillis(),
            tasks = taskDao.getAll().map { it.toDomain() },
            timeBlocks = timeBlockDao.getAll().map { it.toDomain() },
            events = eventDao.getAll().map { it.toDomain() },
            actualActivities = actualActivityDao.getAll().map { it.toDomain() },
            habits = habitDao.getAllHabits().map { it.toDomain() },
            habitTargetHistories = habitDao.getAllTargetHistories().map { it.toDomain() },
            habitLogs = habitDao.getAllLogs().map { it.toDomain() },
        )
        return backupJsonCodec.encode(payload)
    }

    override fun validateBackupJson(rawJson: String): BackupValidationResult =
        backupJsonCodec.decodeAndValidate(rawJson)

    override suspend fun restoreFromBackupJson(
        rawJson: String,
        confirmedDestructiveReplace: Boolean,
    ): RestoreExecutionResult {
        check(confirmedDestructiveReplace) {
            "Destructive restore requires explicit user confirmation."
        }
        val validated = when (val validation = validateBackupJson(rawJson)) {
            is BackupValidationResult.Valid -> validation
            is BackupValidationResult.Invalid -> {
                throw IllegalArgumentException(validation.errors.joinToString("\n"))
            }
        }
        val payload = validated.payload
        val safetyBackupJson = exportBackupJson()

        database.withTransaction {
            appMetadataDao.upsert(
                AppMetadataEntity(
                    key = KEY_PRE_RESTORE_SAFETY_BACKUP,
                    value = safetyBackupJson,
                    updatedAt = timeProvider.nowMillis(),
                ),
            )

            // Child-to-parent deletion preserving explicit foreign-key ordering
            habitDao.deleteAllLogs()
            habitDao.deleteAllTargetHistories()
            habitDao.deleteAllHabits()
            actualActivityDao.deleteAll()
            timeBlockDao.deleteAll()
            taskDao.deleteAll()
            eventDao.deleteAll()

            // Parent-to-child insertion
            payload.tasks.forEach { taskDao.upsert(it.toEntity()) }
            payload.timeBlocks.forEach { timeBlockDao.upsert(it.toEntity()) }
            payload.actualActivities.forEach { actualActivityDao.upsert(it.toEntity()) }
            payload.events.forEach { eventDao.upsert(it.toEntity()) }
            payload.habits.forEach { habitDao.upsertHabit(it.toEntity()) }
            payload.habitTargetHistories.forEach { habitDao.insertTargetHistory(it.toEntity()) }
            payload.habitLogs.forEach { habitDao.insertLog(it.toEntity()) }
        }

        val counts = mapOf(
            "tasks" to payload.tasks.size,
            "timeBlocks" to payload.timeBlocks.size,
            "events" to payload.events.size,
            "actualActivities" to payload.actualActivities.size,
            "habits" to payload.habits.size,
            "habitTargetHistories" to payload.habitTargetHistories.size,
            "habitLogs" to payload.habitLogs.size,
        )
        return RestoreExecutionResult(
            restoredCounts = counts,
            safetyBackupJson = safetyBackupJson,
            warnings = validated.warnings,
        )
    }

    private companion object {
        const val KEY_PRE_RESTORE_SAFETY_BACKUP = "last_pre_restore_safety_backup"
    }
}
