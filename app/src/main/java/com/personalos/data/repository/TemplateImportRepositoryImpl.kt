package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.DateTimeUtils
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
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.template.ImportConflictItem
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportExecutionResult
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateValidationResult
import com.personalos.domain.repository.TemplateImportRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

class TemplateImportRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val habitDao: HabitDao,
    private val taskDao: TaskDao,
    private val p3GrowthDao: P3GrowthDao,
    private val templateJsonCodec: TemplateJsonCodec,
    private val timeProvider: TimeProvider,
) : TemplateImportRepository {

    override fun encodeTemplateJson(payload: TemplatePayload): String =
        templateJsonCodec.encode(payload)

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
        val todayLocal = DateTimeUtils.parseIsoDate(timeProvider.todayIsoDate())
        val zone = DateTimeUtils.parseZoneId(timeProvider.currentZoneId())
        val existingHabits = habitDao.getAllHabits()
        val existingTasks = taskDao.getAll()
        val existingDomains = p3GrowthDao.getAllLifeDomains()
        val existingBlocks = database.timeBlockDao().getAll()
        val existingGoals = p3GrowthDao.getAllGoals()

        val existingHabitIds = existingHabits.map { it.id }.toSet()
        val existingHabitNames = existingHabits.map { it.name.trim().lowercase() }.toSet()
        val existingTaskIds = existingTasks.map { it.id }.toSet()
        val existingTaskTitles = existingTasks.map { it.title.trim().lowercase() }.toSet()
        val existingDomainIds = existingDomains.map { it.id }.toSet()
        val existingDomainNames = existingDomains.map { it.name.trim().lowercase() }.toSet()
        val existingBlockIds = existingBlocks.map { it.id }.toSet()
        val existingBlockSlots = existingBlocks.map {
            Triple(it.date, it.title.trim().lowercase(), it.startAt)
        }.toSet()
        val existingGoalIds = existingGoals.map { it.id }.toSet()
        val existingGoalTitles = existingGoals.map { it.title.trim().lowercase() }.toSet()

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

        payload.goals.forEach { def ->
            val idCollision = def.id != null && def.id in existingGoalIds
            val titleCollision = def.title.trim().lowercase() in existingGoalTitles
            if (idCollision || titleCollision) {
                conflicts += ImportConflictItem(
                    entityType = "Goal",
                    identifier = def.title,
                    reason = if (idCollision) "Matching goal ID already exists" else "Goal title already exists",
                )
            }
        }

        val expandedDatesPerBlock = payload.timeBlocks.map { def ->
            def to def.expandTargetDates(todayLocal)
        }
        expandedDatesPerBlock.forEach { (def, targetDates) ->
            targetDates.forEachIndexed { index, resolvedDate ->
                val startAt = toEpochMillis(resolvedDate, def.startTime, zone)
                val idCollision = index == 0 && def.id != null && def.id in existingBlockIds
                val slotCollision = Triple(resolvedDate, def.title.trim().lowercase(), startAt) in existingBlockSlots
                if (idCollision || slotCollision) {
                    conflicts += ImportConflictItem(
                        entityType = "TimeBlock",
                        identifier = "${def.title} ($resolvedDate)",
                        reason = if (idCollision) {
                            "Matching TimeBlock ID already exists"
                        } else {
                            "TimeBlock at same date & start time already exists"
                        },
                    )
                }
            }
        }

        val previewDomainIds = existingDomainIds + payload.lifeDomains.mapNotNull { it.id }
        val previewWarnings = valid.warnings.toMutableList()
        payload.habits.forEach { def ->
            def.lifeDomainId?.takeIf { it !in previewDomainIds }?.let {
                previewWarnings += "Habit '${def.name}' references unresolved lifeDomainId '$it'; it will be imported without a domain link."
            }
        }
        payload.tasks.forEach { def ->
            def.lifeDomainId?.takeIf { it !in previewDomainIds }?.let {
                previewWarnings += "Task '${def.title}' references unresolved lifeDomainId '$it'; it will be imported without a domain link."
            }
        }
        payload.timeBlocks.forEach { def ->
            def.lifeDomainId?.takeIf { it !in previewDomainIds }?.let {
                previewWarnings += "TimeBlock '${def.title}' references unresolved lifeDomainId '$it'; it will be imported without a domain link."
            }
        }
        payload.goals.forEach { def ->
            def.lifeDomainId?.takeIf { it !in previewDomainIds }?.let {
                previewWarnings += "Goal '${def.title}' references unresolved lifeDomainId '$it'; it will be imported without a domain link."
            }
        }

        return TemplateImportPreview(
            templateName = payload.templateName,
            proposedHabitsCount = payload.habits.size,
            proposedTasksCount = payload.tasks.size,
            proposedLifeDomainsCount = payload.lifeDomains.size,
            proposedTimeBlocksCount = expandedDatesPerBlock.sumOf { it.second.size },
            proposedGoalsCount = payload.goals.size,
            proposedMilestonesCount = payload.goals.sumOf { it.milestones.size },
            conflicts = conflicts,
            warnings = previewWarnings,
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
        val todayLocal = DateTimeUtils.parseIsoDate(today)
        val zoneIdStr = timeProvider.currentZoneId()
        val zone = DateTimeUtils.parseZoneId(zoneIdStr)

        var importedHabits = 0
        var importedTasks = 0
        var importedDomains = 0
        var importedTimeBlocks = 0
        var importedGoals = 0
        var importedMilestones = 0
        var skippedConflicts = 0

        database.withTransaction {
            val existingHabits = habitDao.getAllHabits()
            val existingHabitIds = existingHabits.map { it.id }.toMutableSet()
            val habitIdByName = existingHabits.associate { it.name.trim().lowercase() to it.id }.toMutableMap()

            val existingTasks = taskDao.getAll()
            val existingTaskIds = existingTasks.map { it.id }.toMutableSet()
            val taskIdByTitle = existingTasks.associate { it.title.trim().lowercase() to it.id }.toMutableMap()

            val existingDomains = p3GrowthDao.getAllLifeDomains()
            val existingDomainIds = existingDomains.map { it.id }.toMutableSet()
            val existingDomainById = existingDomains.associateBy { it.id }.toMutableMap()
            val existingDomainByName = existingDomains.associateBy { it.name.trim().lowercase() }.toMutableMap()

            val timeBlockDao = database.timeBlockDao()
            val existingBlocks = timeBlockDao.getAll()
            val existingBlockIds = existingBlocks.map { it.id }.toMutableSet()
            val existingBlockSlots = existingBlocks.map {
                Triple(it.date, it.title.trim().lowercase(), it.startAt)
            }.toMutableSet()

            val existingGoals = p3GrowthDao.getAllGoals()
            val existingGoalIds = existingGoals.map { it.id }.toMutableSet()
            val existingGoalTitles = existingGoals.map { it.title.trim().lowercase() }.toMutableSet()

            val domainIdMap = mutableMapOf<String, String>()
            val habitIdMap = mutableMapOf<String, String>()
            val taskIdMap = mutableMapOf<String, String>()

            preview.payload.lifeDomains.forEach { def ->
                val nameKey = def.name.trim().lowercase()
                val idConflict = def.id != null && def.id in existingDomainIds
                val nameConflict = nameKey in existingDomainByName
                val hasConflict = idConflict || nameConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    val existingEntity = def.id?.let { existingDomainById[it] } ?: existingDomainByName.getValue(nameKey)
                    val newMission = def.mission ?: existingEntity.mission
                    val newDescription = def.description ?: existingEntity.description
                    val newColorToken = def.colorToken ?: existingEntity.colorToken
                    val shouldEnrich = newMission != existingEntity.mission ||
                        newDescription != existingEntity.description ||
                        newColorToken != existingEntity.colorToken
                    if (shouldEnrich) {
                        val updatedEntity = existingEntity.copy(
                            mission = newMission,
                            description = newDescription,
                            colorToken = newColorToken,
                            updatedAt = now,
                        )
                        p3GrowthDao.upsertLifeDomain(updatedEntity)
                        existingDomainById[updatedEntity.id] = updatedEntity
                        existingDomainByName[updatedEntity.name.trim().lowercase()] = updatedEntity
                        importedDomains++
                    } else {
                        skippedConflicts++
                    }
                    if (def.id != null) domainIdMap[def.id] = existingEntity.id
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalName = if (nameConflict) "${def.name} (Imported)" else def.name
                    val domain = LifeDomain(
                        id = finalId,
                        name = finalName,
                        mission = def.mission,
                        description = def.description,
                        colorToken = def.colorToken,
                        sortOrder = def.sortOrder,
                        createdAt = now,
                        updatedAt = now,
                    )
                    val entity = domain.toEntity()
                    p3GrowthDao.upsertLifeDomain(entity)
                    existingDomainIds += finalId
                    existingDomainById[finalId] = entity
                    existingDomainByName[finalName.trim().lowercase()] = entity
                    if (def.id != null) domainIdMap[def.id] = finalId
                    importedDomains++
                }
            }

            preview.payload.habits.forEach { def ->
                val nameKey = def.name.trim().lowercase()
                val idConflict = def.id != null && def.id in existingHabitIds
                val nameConflict = nameKey in habitIdByName
                val hasConflict = idConflict || nameConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    val matchedId = if (idConflict) def.id else habitIdByName.getValue(nameKey)
                    if (def.id != null) habitIdMap[def.id] = matchedId
                    skippedConflicts++
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalName = if (nameConflict) "${def.name} (Imported)" else def.name
                    val resolvedDomainId = def.lifeDomainId?.let { refId ->
                        domainIdMap[refId] ?: refId.takeIf { it in existingDomainIds }
                    }
                    val habit = Habit(
                        id = finalId,
                        name = finalName,
                        description = def.description,
                        trackingType = def.trackingType,
                        frequency = def.frequency,
                        unit = def.unit,
                        lifeDomainId = resolvedDomainId,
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
                    habitIdByName[finalName.trim().lowercase()] = finalId
                    if (def.id != null) habitIdMap[def.id] = finalId
                    importedHabits++
                }
            }

            preview.payload.tasks.forEach { def ->
                val titleKey = def.title.trim().lowercase()
                val idConflict = def.id != null && def.id in existingTaskIds
                val titleConflict = titleKey in taskIdByTitle
                val hasConflict = idConflict || titleConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    val matchedId = if (idConflict) def.id else taskIdByTitle.getValue(titleKey)
                    if (def.id != null) taskIdMap[def.id] = matchedId
                    skippedConflicts++
                } else {
                    val finalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalTitle = if (titleConflict) "${def.title} (Imported)" else def.title
                    val resolvedDomainId = def.lifeDomainId?.let { refId ->
                        domainIdMap[refId] ?: refId.takeIf { it in existingDomainIds }
                    }
                    val resolvedDeadline = def.deadlineDate
                        ?: def.dueDayOffset?.let { DateTimeUtils.toIsoDate(todayLocal.plusDays(it.toLong())) }
                    val task = Task(
                        id = finalId,
                        title = finalTitle,
                        description = def.description,
                        status = TaskStatus.NOT_STARTED,
                        priority = def.priority,
                        deadlineDate = resolvedDeadline,
                        recurrencePattern = def.recurrence,
                        lifeDomainId = resolvedDomainId,
                        createdAt = now,
                        updatedAt = now,
                    )
                    taskDao.upsert(task.toEntity())
                    existingTaskIds += finalId
                    taskIdByTitle[finalTitle.trim().lowercase()] = finalId
                    if (def.id != null) taskIdMap[def.id] = finalId
                    importedTasks++
                }
            }

            preview.payload.goals.forEach { def ->
                val titleKey = def.title.trim().lowercase()
                val idConflict = def.id != null && def.id in existingGoalIds
                val titleConflict = titleKey in existingGoalTitles
                val hasConflict = idConflict || titleConflict

                if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                    skippedConflicts++
                } else {
                    val finalGoalId = if (!idConflict && def.id != null) def.id else IdGenerator.newId()
                    val finalTitle = if (titleConflict) "${def.title} (Imported)" else def.title
                    val resolvedDomainId = def.lifeDomainId?.let { refId ->
                        domainIdMap[refId] ?: refId.takeIf { it in existingDomainIds }
                    }
                    val resolvedTargetDate = def.targetDate
                        ?: def.targetDayOffset?.let { DateTimeUtils.toIsoDate(todayLocal.plusDays(it.toLong())) }
                    val goal = Goal(
                        id = finalGoalId,
                        title = finalTitle,
                        description = def.description,
                        lifeDomainId = resolvedDomainId,
                        targetDate = resolvedTargetDate,
                        status = GoalStatus.ACTIVE,
                        createdAt = now,
                        updatedAt = now,
                    )
                    p3GrowthDao.upsertGoal(goal.toEntity())
                    existingGoalIds += finalGoalId
                    existingGoalTitles += finalTitle.trim().lowercase()
                    importedGoals++

                    def.milestones.forEachIndexed { idx, milestoneTitle ->
                        val milestone = Milestone(
                            id = IdGenerator.newId(),
                            goalId = finalGoalId,
                            title = milestoneTitle,
                            sortOrder = idx,
                            createdAt = now,
                            updatedAt = now,
                        )
                        p3GrowthDao.upsertMilestone(milestone.toEntity())
                        importedMilestones++
                    }
                }
            }

            preview.payload.timeBlocks.forEach { def ->
                val targetDates = def.expandTargetDates(todayLocal)
                val isRecurringDef = def.daysOfWeek.isNotEmpty() || def.recurrence != RecurrencePattern.NONE
                val blockSeriesId = if (isRecurringDef && targetDates.isNotEmpty()) IdGenerator.newId() else null
                var importedInSeries = 0
                var resolvedSeriesTitle = def.title
                var resolvedSeriesTaskId: String? = null
                var resolvedSeriesDomainId: String? = null
                var resolvedSeriesNote: String? = null

                targetDates.forEachIndexed { index, resolvedDate ->
                    val startAt = toEpochMillis(resolvedDate, def.startTime, zone)
                    val endAt = toEpochMillis(resolvedDate, def.endTime, zone)
                    val idConflict = index == 0 && def.id != null && def.id in existingBlockIds
                    val slotConflict = Triple(resolvedDate, def.title.trim().lowercase(), startAt) in existingBlockSlots
                    val hasConflict = idConflict || slotConflict

                    if (hasConflict && strategy == ImportConflictStrategy.SKIP_CONFLICTS) {
                        skippedConflicts++
                    } else {
                        val finalId = if (!idConflict && index == 0 && def.id != null) def.id else IdGenerator.newId()
                        val finalTitle = if (slotConflict) "${def.title} (Imported)" else def.title
                        val resolvedTaskId = def.taskId?.let { refId ->
                            taskIdMap[refId] ?: refId.takeIf { it in existingTaskIds }
                        }
                        val resolvedHabitId = def.habitId?.let { refId ->
                            habitIdMap[refId] ?: refId.takeIf { it in existingHabitIds }
                        }
                        val resolvedDomainId = def.lifeDomainId?.let { refId ->
                            domainIdMap[refId] ?: refId.takeIf { it in existingDomainIds }
                        }
                        val combinedNote = listOfNotNull(
                            def.category?.trim()?.ifBlank { null },
                            def.note?.trim()?.ifBlank { null },
                        ).distinct().joinToString(" · ").ifBlank { null }

                        if (importedInSeries == 0) {
                            resolvedSeriesTitle = finalTitle
                            resolvedSeriesTaskId = resolvedTaskId
                            resolvedSeriesDomainId = resolvedDomainId
                            resolvedSeriesNote = combinedNote
                        }

                        val block = TimeBlock(
                            id = finalId,
                            title = finalTitle,
                            date = resolvedDate,
                            startAt = startAt,
                            endAt = endAt,
                            zoneId = zoneIdStr,
                            status = TimeBlockStatus.PLANNED,
                            taskId = resolvedTaskId,
                            habitId = resolvedHabitId,
                            lifeDomainId = resolvedDomainId,
                            seriesId = blockSeriesId,
                            seriesOccurrenceDate = if (blockSeriesId != null) resolvedDate else null,
                            note = combinedNote,
                            createdAt = now,
                            updatedAt = now,
                        )
                        timeBlockDao.upsert(block.toEntity())
                        existingBlockIds += finalId
                        existingBlockSlots += Triple(resolvedDate, finalTitle.trim().lowercase(), startAt)
                        importedTimeBlocks++
                        importedInSeries++
                    }
                }

                if (blockSeriesId != null && importedInSeries > 0) {
                    val effectivePattern = if (def.daysOfWeek.isNotEmpty()) {
                        RecurrencePattern.CUSTOM_DAYS
                    } else {
                        def.recurrence
                    }
                    val canonicalDays = if (def.daysOfWeek.isNotEmpty()) {
                        RecurrencePattern.formatRecurrenceDays(
                            def.daysOfWeek.map { RecurrencePattern.parseDayOfWeek(it) },
                        )
                    } else {
                        null
                    }
                    val series = TimeBlockSeries(
                        id = blockSeriesId,
                        title = resolvedSeriesTitle,
                        startTime = def.startTime,
                        endTime = def.endTime,
                        zoneId = zoneIdStr,
                        recurrencePattern = effectivePattern,
                        recurrenceDays = canonicalDays,
                        anchorDate = targetDates.first(),
                        endDate = if (def.repeatCount != null) targetDates.last() else null,
                        isActive = def.repeatCount == null,
                        taskId = resolvedSeriesTaskId,
                        lifeDomainId = resolvedSeriesDomainId,
                        note = resolvedSeriesNote,
                        createdAt = now,
                        updatedAt = now,
                    )
                    database.timeBlockSeriesDao().upsert(series.toEntity())
                }
            }
        }

        return TemplateImportExecutionResult(
            importedHabitsCount = importedHabits,
            importedTasksCount = importedTasks,
            importedLifeDomainsCount = importedDomains,
            importedTimeBlocksCount = importedTimeBlocks,
            importedGoalsCount = importedGoals,
            importedMilestonesCount = importedMilestones,
            skippedConflictsCount = skippedConflicts,
            warnings = preview.warnings,
        )
    }

    private fun toEpochMillis(
        isoDate: String,
        hourMinute: String,
        zone: ZoneId,
    ): Long {
        val date = DateTimeUtils.parseIsoDate(isoDate)
        val time = LocalTime.parse(hourMinute.trim())
        return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
    }
}
