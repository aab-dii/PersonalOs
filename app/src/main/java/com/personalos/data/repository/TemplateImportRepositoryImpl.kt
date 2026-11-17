package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.data.backup.TemplateJsonCodec
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.dao.P3GrowthDao
import com.personalos.data.local.dao.TaskDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.template.ImportConflictItem
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportExecutionResult
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.model.template.TemplateValidationResult
import com.personalos.domain.repository.TemplateImportRepository
import javax.inject.Inject

class TemplateImportRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val habitDao: HabitDao,
    private val taskDao: TaskDao,
    private val p3GrowthDao: P3GrowthDao,
    private val templateJsonCodec: TemplateJsonCodec,
    private val timeProvider: TimeProvider,
) : TemplateImportRepository {

    override fun validateTemplateJson(rawJson: String): TemplateValidationResult =
        templateJsonCodec.decodeAndValidate(rawJson)

    override suspend fun previewTemplateImport(rawJson: String): TemplateImportPreview {
        val valid = when (val result = validateTemplateJson(rawJson)) {
            is TemplateValidationResult.Valid -> result
            is TemplateValidationResult.Invalid -> {
                throw IllegalArgumentException(result.errors.joinToString("\n"))
            }
        }
        val payload = valid.payload
        val existingHabits = habitDao.getAllHabits()
        val existingTasks = taskDao.getAll()
        val existingDomains = p3GrowthDao.getAllLifeDomains()

        val existingHabitIds = existingHabits.map { it.id }.toSet()
        val existingHabitNames = existingHabits.map { it.name.trim().lowercase() }.toSet()
        val existingTaskIds = existingTasks.map { it.id }.toSet()
        val existingTaskTitles = existingTasks.map { it.title.trim().lowercase() }.toSet()
        val existingDomainIds = existingDomains.map { it.id }.toSet()
        val existingDomainNames = existingDomains.map { it.name.trim().lowercase() }.toSet()

        val conflicts = mutableListOf<ImportConflictItem>()
        payload.habits.forEach { def ->
            val idCollision = def.id != null && def.id in existingHabitIds
            val nameCollision = def.name.trim().lowercase() in existingHabitNames
            if (idCollision || nameCollision) {
                conflicts += ImportConflictItem(
                    entityType = "Habit",
                    identifier = def.name,
                    reason = if (idCollision) "Matching habit ID already exists" else "Habit name already exists",
                )
            }
        }
        payload.tasks.forEach { def ->
            val idCollision = def.id != null && def.id in existingTaskIds
            val titleCollision = def.title.trim().lowercase() in existingTaskTitles
            if (idCollision || titleCollision) {
                conflicts += ImportConflictItem(
                    entityType = "Task",
                    identifier = def.title,
                    reason = if (idCollision) "Matching task ID already exists" else "Task title already exists",
                )
            }
        }

        payload.lifeDomains.forEach { def ->
            val idCollision = def.id != null && def.id in existingDomainIds
            val nameCollision = def.name.trim().lowercase() in existingDomainNames
            if (idCollision || nameCollision) {
                conflicts += ImportConflictItem(
                    entityType = "LifeDomain",
                    identifier = def.name,
                    reason = if (idCollision) "Matching domain ID already exists" else "LifeDomain name already exists",
                )
            }
        }

        return TemplateImportPreview(
            templateName = payload.templateName,
            proposedHabitsCount = payload.habits.size,
            proposedTasksCount = payload.tasks.size,
            proposedLifeDomainsCount = payload.lifeDomains.size,
            conflicts = conflicts,
            warnings = valid.warnings,
            payload = payload,
        )
    }

    override suspend fun applyTemplateImport(
        rawJson: String,
        strategy: ImportConflictStrategy,
    ): TemplateImportExecutionResult {
        val preview = previewTemplateImport(rawJson)
        val now = timeProvider.nowMillis()
        val today = timeProvider.todayIsoDate()

        var importedHabits = 0
        var importedTasks = 0
        var importedDomains = 0
        var skippedConflicts = 0

        database.withTransaction {
            val existingHabits = habitDao.getAllHabits()
            val existingHabitIds = existingHabits.map { it.id }.toMutableSet()
            val existingHabitNames = existingHabits.map { it.name.trim().lowercase() }.toMutableSet()

            val existingTasks = taskDao.getAll()
            val existingTaskIds = existingTasks.map { it.id }.toMutableSet()
            val existingTaskTitles = existingTasks.map { it.title.trim().lowercase() }.toMutableSet()

            val existingDomains = p3GrowthDao.getAllLifeDomains()
            val existingDomainIds = existingDomains.map { it.id }.toMutableSet()
            val existingDomainNames = existingDomains.map { it.name.trim().lowercase() }.toMutableSet()

            preview.payload.lifeDomains.forEach { def ->
                val idConflict = def.id != null && def.id in existingDomainIds
                val nameConflict = def.name.trim().lowercase() in existingDomainNames
                val hasConflict = idConflict || nameConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    skippedConflicts++
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalName = if (nameConflict) "${def.name} (Imported)" else def.name
                    val domain = LifeDomain(
                        id = finalId,
                        name = finalName,
                        description = def.description,
                        colorToken = def.colorToken,
                        sortOrder = def.sortOrder,
                        createdAt = now,
                        updatedAt = now,
                    )
                    p3GrowthDao.upsertLifeDomain(domain.toEntity())
                    existingDomainIds += finalId
                    existingDomainNames += finalName.trim().lowercase()
                    importedDomains++
                }
            }

            preview.payload.habits.forEach { def ->
                val idConflict = def.id != null && def.id in existingHabitIds
                val nameConflict = def.name.trim().lowercase() in existingHabitNames
                val hasConflict = idConflict || nameConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    skippedConflicts++
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalName = if (nameConflict) "${def.name} (Imported)" else def.name
                    val habit = Habit(
                        id = finalId,
                        name = finalName,
                        description = def.description,
                        trackingType = def.trackingType,
                        frequency = def.frequency,
                        unit = def.unit,
                        createdAt = now,
                        updatedAt = now,
                    )
                    val initialTarget = HabitTargetHistory(
                        id = IdGenerator.newId(),
                        habitId = finalId,
                        targetValue = def.targetValue,
                        frequency = def.frequency,
                        unit = def.unit,
                        effectiveFrom = today,
                        createdAt = now,
                    )
                    habitDao.upsertHabit(habit.toEntity())
                    habitDao.insertTargetHistory(initialTarget.toEntity())
                    existingHabitIds += finalId
                    existingHabitNames += finalName.trim().lowercase()
                    importedHabits++
                }
            }

            preview.payload.tasks.forEach { def ->
                val idConflict = def.id != null && def.id in existingTaskIds
                val titleConflict = def.title.trim().lowercase() in existingTaskTitles
                val hasConflict = idConflict || titleConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    skippedConflicts++
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalTitle = if (titleConflict) "${def.title} (Imported)" else def.title
                    val task = Task(
                        id = finalId,
                        title = finalTitle,
                        description = def.description,
                        status = TaskStatus.NOT_STARTED,
                        priority = def.priority,
                        deadlineDate = def.deadlineDate,
                        createdAt = now,
                        updatedAt = now,
                    )
                    taskDao.upsert(task.toEntity())
                    existingTaskIds += finalId
                    existingTaskTitles += finalTitle.trim().lowercase()
                    importedTasks++
                }
            }
        }

        return TemplateImportExecutionResult(
            importedHabitsCount = importedHabits,
            importedTasksCount = importedTasks,
            importedLifeDomainsCount = importedDomains,
            skippedConflictsCount = skippedConflicts,
            warnings = preview.warnings,
        )
    }
}
