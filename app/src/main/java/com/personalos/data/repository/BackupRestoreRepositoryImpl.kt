package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.TimeProvider
import com.personalos.data.backup.BackupJsonCodec
import com.personalos.data.local.dao.ActualActivityDao
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.EventDao
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.P3GrowthDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.dao.TimeBlockDao
import com.personalos.data.local.dao.TimeBlockSeriesDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.backup.RestoreExecutionResult
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.P3GrowthRepository
import javax.inject.Inject

class BackupRestoreRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val appMetadataDao: AppMetadataDao,
    private val taskDao: TaskDao,
    private val timeBlockDao: TimeBlockDao,
    private val timeBlockSeriesDao: TimeBlockSeriesDao,
    private val eventDao: EventDao,
    private val actualActivityDao: ActualActivityDao,
    private val habitDao: HabitDao,
    private val p3GrowthDao: P3GrowthDao,
    private val backupJsonCodec: BackupJsonCodec,
    private val timeProvider: TimeProvider,
) : BackupRestoreRepository {

    override suspend fun exportBackupJson(): String {
        val vision = appMetadataDao.getByKey(P3GrowthRepository.KEY_LIFE_VISION_STATEMENT)
            ?.value?.trim()?.ifBlank { null }
        val payload = BackupPayload(
            exportedAt = timeProvider.nowMillis(),
            tasks = taskDao.getAll().map { it.toDomain() },
            timeBlocks = timeBlockDao.getAll().map { it.toDomain() },
            timeBlockSeries = timeBlockSeriesDao.getAll().map { it.toDomain() },
            events = eventDao.getAll().map { it.toDomain() },
            actualActivities = actualActivityDao.getAll().map { it.toDomain() },
            habits = habitDao.getAllHabits().map { it.toDomain() },
            habitTargetHistories = habitDao.getAllTargetHistories().map { it.toDomain() },
            habitLogs = habitDao.getAllLogs().map { it.toDomain() },
            lifeVisionStatement = vision,
            lifeDomains = p3GrowthDao.getAllLifeDomains().map { it.toDomain() },
            personalValues = p3GrowthDao.getAllPersonalValues().map { it.toDomain() },
            goals = p3GrowthDao.getAllGoals().map { it.toDomain() },
            milestones = p3GrowthDao.getAllMilestones().map { it.toDomain() },
            journalEntries = p3GrowthDao.getAllJournalEntries().map { it.toDomain() },
            reflectionEntries = p3GrowthDao.getAllReflectionEntries().map { it.toDomain() },
            learningItems = p3GrowthDao.getAllLearningItems().map { it.toDomain() },
            skillCompetencies = p3GrowthDao.getAllSkills().map { it.toDomain() },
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
            p3GrowthDao.deleteAllMilestones()
            p3GrowthDao.deleteAllJournalEntries()
            p3GrowthDao.deleteAllReflectionEntries()
            p3GrowthDao.deleteAllLearningItems()
            p3GrowthDao.deleteAllSkills()
            p3GrowthDao.deleteAllGoals()
            p3GrowthDao.deleteAllLifeDomains()
            p3GrowthDao.deleteAllPersonalValues()
            habitDao.deleteAllLogs()
            habitDao.deleteAllTargetHistories()
            habitDao.deleteAllHabits()
            actualActivityDao.deleteAll()
            timeBlockDao.deleteAll()
            timeBlockSeriesDao.deleteAll()
            taskDao.deleteAll()
            eventDao.deleteAll()

            // Parent-to-child insertion
            val vision = payload.lifeVisionStatement?.trim()?.ifBlank { null }
            if (vision != null) {
                appMetadataDao.upsert(
                    AppMetadataEntity(
                        key = P3GrowthRepository.KEY_LIFE_VISION_STATEMENT,
                        value = vision,
                        updatedAt = timeProvider.nowMillis(),
                    ),
                )
            } else {
                appMetadataDao.deleteByKey(P3GrowthRepository.KEY_LIFE_VISION_STATEMENT)
            }
            payload.lifeDomains.forEach { p3GrowthDao.upsertLifeDomain(it.toEntity()) }
            payload.personalValues.forEach { p3GrowthDao.upsertPersonalValue(it.toEntity()) }
            payload.goals.forEach { p3GrowthDao.upsertGoal(it.toEntity()) }
            payload.milestones.forEach { p3GrowthDao.upsertMilestone(it.toEntity()) }
            payload.journalEntries.forEach { p3GrowthDao.upsertJournalEntry(it.toEntity()) }
            payload.reflectionEntries.forEach { p3GrowthDao.upsertReflectionEntry(it.toEntity()) }
            payload.learningItems.forEach { p3GrowthDao.upsertLearningItem(it.toEntity()) }
            payload.skillCompetencies.forEach { p3GrowthDao.upsertSkillCompetency(it.toEntity()) }
            payload.tasks.forEach { taskDao.upsert(it.toEntity()) }
            payload.timeBlockSeries.forEach { timeBlockSeriesDao.upsert(it.toEntity()) }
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
            "timeBlockSeries" to payload.timeBlockSeries.size,
            "events" to payload.events.size,
            "actualActivities" to payload.actualActivities.size,
            "habits" to payload.habits.size,
            "habitTargetHistories" to payload.habitTargetHistories.size,
            "habitLogs" to payload.habitLogs.size,
            "lifeDomains" to payload.lifeDomains.size,
            "personalValues" to payload.personalValues.size,
            "goals" to payload.goals.size,
            "milestones" to payload.milestones.size,
            "journalEntries" to payload.journalEntries.size,
            "reflectionEntries" to payload.reflectionEntries.size,
            "learningItems" to payload.learningItems.size,
            "skillCompetencies" to payload.skillCompetencies.size,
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
