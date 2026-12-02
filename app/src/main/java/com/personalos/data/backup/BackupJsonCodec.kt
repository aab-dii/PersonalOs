package com.personalos.data.backup

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.backup.BACKUP_FORMAT_ID
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.backup.CURRENT_BACKUP_FORMAT_VERSION
import com.personalos.domain.model.backup.LEGACY_BACKUP_FORMAT_VERSION
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupJsonCodec @Inject constructor() {

    fun encode(payload: BackupPayload): String {
        val dto = BackupPayloadDto(
            format = payload.format,
            formatVersion = payload.formatVersion,
            exportedAt = payload.exportedAt,
            appSchemaVersion = payload.appSchemaVersion,
            tasks = payload.tasks.map { it.toDto() },
            timeBlocks = payload.timeBlocks.map { it.toDto() },
            timeBlockSeries = payload.timeBlockSeries.map { it.toDto() },
            events = payload.events.map { it.toDto() },
            actualActivities = payload.actualActivities.map { it.toDto() },
            habits = payload.habits.map { it.toDto() },
            habitTargetHistories = payload.habitTargetHistories.map { it.toDto() },
            habitLogs = payload.habitLogs.map { it.toDto() },
            lifeVisionStatement = payload.lifeVisionStatement,
            lifeDomains = payload.lifeDomains.map { it.toDto() },
            personalValues = payload.personalValues.map { it.toDto() },
            goals = payload.goals.map { it.toDto() },
            milestones = payload.milestones.map { it.toDto() },
            journalEntries = payload.journalEntries.map { it.toDto() },
            reflectionEntries = payload.reflectionEntries.map { it.toDto() },
            learningItems = payload.learningItems.map { it.toDto() },
            skillCompetencies = payload.skillCompetencies.map { it.toDto() },
        )
        return JsonValidationSupport.codecJson.encodeToString(dto)
    }

    fun decodeAndValidate(rawJson: String): BackupValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val root = JsonValidationSupport.parseRootObject(rawJson, errors)
            ?: return BackupValidationResult.Invalid(errors)

        val format = JsonValidationSupport.requireString(root, "format", errors, "backup root")
        if (format != null && format != BACKUP_FORMAT_ID) {
            errors += "Invalid format '$format'. Expected '$BACKUP_FORMAT_ID' (templates cannot be restored as backups)."
        }

        val version = JsonValidationSupport.requireInt(root, "formatVersion", errors, "backup root")
        if (version != null) {
            when {
                version > CURRENT_BACKUP_FORMAT_VERSION -> {
                    errors += "Unsupported future backup formatVersion: $version " +
                        "(maximum supported is $CURRENT_BACKUP_FORMAT_VERSION)."
                }
                version < LEGACY_BACKUP_FORMAT_VERSION -> {
                    errors += "Unsupported backup formatVersion: $version."
                }
            }
        }

        if (root["exportedAt"] == null) {
            errors += "Missing required field 'exportedAt' in backup root."
        }

        if (errors.isNotEmpty()) {
            return BackupValidationResult.Invalid(errors)
        }

        JsonValidationSupport.collectUnknownKeys(root, KNOWN_ROOT_KEYS, "backup root", warnings)
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["tasks"] as? JsonArray,
            KNOWN_TASK_KEYS,
            "tasks",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["timeBlocks"] as? JsonArray,
            KNOWN_TIME_BLOCK_KEYS,
            "timeBlocks",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["timeBlockSeries"] as? JsonArray,
            KNOWN_TIME_BLOCK_SERIES_KEYS,
            "timeBlockSeries",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["events"] as? JsonArray,
            KNOWN_EVENT_KEYS,
            "events",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["actualActivities"] as? JsonArray,
            KNOWN_ACTIVITY_KEYS,
            "actualActivities",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["habits"] as? JsonArray,
            KNOWN_HABIT_KEYS,
            "habits",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["habitTargetHistories"] as? JsonArray,
            KNOWN_HABIT_TARGET_KEYS,
            "habitTargetHistories",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["habitLogs"] as? JsonArray,
            KNOWN_HABIT_LOG_KEYS,
            "habitLogs",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["lifeDomains"] as? JsonArray,
            KNOWN_LIFE_DOMAIN_KEYS,
            "lifeDomains",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["personalValues"] as? JsonArray,
            KNOWN_PERSONAL_VALUE_KEYS,
            "personalValues",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["goals"] as? JsonArray,
            KNOWN_GOAL_KEYS,
            "goals",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["milestones"] as? JsonArray,
            KNOWN_MILESTONE_KEYS,
            "milestones",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["journalEntries"] as? JsonArray,
            KNOWN_JOURNAL_KEYS,
            "journalEntries",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["reflectionEntries"] as? JsonArray,
            KNOWN_REFLECTION_KEYS,
            "reflectionEntries",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["learningItems"] as? JsonArray,
            KNOWN_LEARNING_KEYS,
            "learningItems",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["skillCompetencies"] as? JsonArray,
            KNOWN_SKILL_KEYS,
            "skillCompetencies",
            warnings,
        )

        val dto = runCatching {
            JsonValidationSupport.codecJson.decodeFromJsonElement<BackupPayloadDto>(root)
        }.getOrElse { ex ->
            return BackupValidationResult.Invalid(
                listOf("Invalid backup field types or missing required properties: ${ex.message}"),
            )
        }

        val migratedFrom = if (version == LEGACY_BACKUP_FORMAT_VERSION) {
            warnings += "Migrated legacy backup formatVersion 0 to version $CURRENT_BACKUP_FORMAT_VERSION."
            LEGACY_BACKUP_FORMAT_VERSION
        } else {
            null
        }

        val tasks = dto.tasks.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "tasks[$idx]: ${ex.message ?: "invalid task"}"
                null
            }
        }
        val timeBlocks = dto.timeBlocks.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain(defaultZoneId = "UTC") }.getOrElse { ex ->
                errors += "timeBlocks[$idx]: ${ex.message ?: "invalid timeBlock"}"
                null
            }
        }
        val timeBlockSeries = dto.timeBlockSeries.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "timeBlockSeries[$idx]: ${ex.message ?: "invalid timeBlockSeries"}"
                null
            }
        }
        val events = dto.events.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain(defaultZoneId = "UTC") }.getOrElse { ex ->
                errors += "events[$idx]: ${ex.message ?: "invalid event"}"
                null
            }
        }
        val actualActivities = dto.actualActivities.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain(defaultZoneId = "UTC") }.getOrElse { ex ->
                errors += "actualActivities[$idx]: ${ex.message ?: "invalid actualActivity"}"
                null
            }
        }
        val habits = dto.habits.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "habits[$idx]: ${ex.message ?: "invalid habit"}"
                null
            }
        }
        val histories = dto.habitTargetHistories.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "habitTargetHistories[$idx]: ${ex.message ?: "invalid target history"}"
                null
            }
        }
        val logs = dto.habitLogs.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "habitLogs[$idx]: ${ex.message ?: "invalid habit log"}"
                null
            }
        }
        val lifeDomains = dto.lifeDomains.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "lifeDomains[$idx]: ${ex.message ?: "invalid life domain"}"
                null
            }
        }
        val personalValues = dto.personalValues.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "personalValues[$idx]: ${ex.message ?: "invalid personal value"}"
                null
            }
        }
        val goals = dto.goals.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "goals[$idx]: ${ex.message ?: "invalid goal"}"
                null
            }
        }
        val milestones = dto.milestones.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "milestones[$idx]: ${ex.message ?: "invalid milestone"}"
                null
            }
        }
        val journalEntries = dto.journalEntries.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "journalEntries[$idx]: ${ex.message ?: "invalid journal entry"}"
                null
            }
        }
        val reflectionEntries = dto.reflectionEntries.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "reflectionEntries[$idx]: ${ex.message ?: "invalid reflection entry"}"
                null
            }
        }
        val learningItems = dto.learningItems.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "learningItems[$idx]: ${ex.message ?: "invalid learning item"}"
                null
            }
        }
        val skillCompetencies = dto.skillCompetencies.mapIndexedNotNull { idx, item ->
            runCatching { item.toDomain() }.getOrElse { ex ->
                errors += "skillCompetencies[$idx]: ${ex.message ?: "invalid skill competency"}"
                null
            }
        }

        JsonValidationSupport.findDuplicateIds(tasks.map { it.id }, "Task", errors)
        JsonValidationSupport.findDuplicateIds(timeBlocks.map { it.id }, "TimeBlock", errors)
        JsonValidationSupport.findDuplicateIds(timeBlockSeries.map { it.id }, "TimeBlockSeries", errors)
        JsonValidationSupport.findDuplicateIds(events.map { it.id }, "Event", errors)
        JsonValidationSupport.findDuplicateIds(actualActivities.map { it.id }, "ActualActivity", errors)
        JsonValidationSupport.findDuplicateIds(habits.map { it.id }, "Habit", errors)
        JsonValidationSupport.findDuplicateIds(histories.map { it.id }, "HabitTargetHistory", errors)
        JsonValidationSupport.findDuplicateIds(logs.map { it.id }, "HabitLog", errors)
        JsonValidationSupport.findDuplicateIds(lifeDomains.map { it.id }, "LifeDomain", errors)
        JsonValidationSupport.findDuplicateIds(personalValues.map { it.id }, "PersonalValue", errors)
        JsonValidationSupport.findDuplicateIds(goals.map { it.id }, "Goal", errors)
        JsonValidationSupport.findDuplicateIds(milestones.map { it.id }, "Milestone", errors)
        JsonValidationSupport.findDuplicateIds(journalEntries.map { it.id }, "JournalEntry", errors)
        JsonValidationSupport.findDuplicateIds(reflectionEntries.map { it.id }, "ReflectionEntry", errors)
        JsonValidationSupport.findDuplicateIds(learningItems.map { it.id }, "LearningItem", errors)
        JsonValidationSupport.findDuplicateIds(skillCompetencies.map { it.id }, "SkillCompetency", errors)

        val taskIds = tasks.map { it.id }.toSet()
        val timeBlockIds = timeBlocks.map { it.id }.toSet()
        val habitIds = habits.map { it.id }.toSet()
        val historyById = histories.associateBy { it.id }
        val lifeDomainIds = lifeDomains.map { it.id }.toSet()
        val goalIds = goals.map { it.id }.toSet()

        timeBlocks.forEach { block ->
            val taskId = block.taskId
            if (taskId != null && taskId !in taskIds) {
                errors += "TimeBlock '${block.id}' references missing taskId '$taskId'."
            }
        }

        val seenActivityBlocks = HashSet<String>()
        actualActivities.forEach { activity ->
            val blockId = activity.timeBlockId
            if (blockId != null) {
                if (blockId !in timeBlockIds) {
                    errors += "ActualActivity '${activity.id}' references missing timeBlockId '$blockId'."
                } else if (!seenActivityBlocks.add(blockId)) {
                    errors += "Duplicate ActualActivity reference to timeBlockId '$blockId'."
                }
            }
        }

        histories.forEach { history ->
            if (history.habitId !in habitIds) {
                errors += "HabitTargetHistory '${history.id}' references missing habitId '${history.habitId}'."
            }
        }

        val seenHabitDates = HashSet<Pair<String, String>>()
        logs.forEach { log ->
            if (log.habitId !in habitIds) {
                errors += "HabitLog '${log.id}' references missing habitId '${log.habitId}'."
            }
            val target = historyById[log.targetHistoryId]
            if (target == null) {
                errors += "HabitLog '${log.id}' references missing targetHistoryId '${log.targetHistoryId}'."
            } else if (target.habitId != log.habitId) {
                errors += "HabitLog '${log.id}' targetHistoryId '${log.targetHistoryId}' belongs to a different habit."
            }
            if (!seenHabitDates.add(log.habitId to log.date)) {
                errors += "Duplicate HabitLog for habitId='${log.habitId}' and date='${log.date}'."
            }
        }

        goals.forEach { goal ->
            val domainId = goal.lifeDomainId
            if (domainId != null && domainId !in lifeDomainIds) {
                errors += "Goal '${goal.id}' references missing lifeDomainId '$domainId'."
            }
        }
        milestones.forEach { milestone ->
            if (milestone.goalId !in goalIds) {
                errors += "Milestone '${milestone.id}' references missing goalId '${milestone.goalId}'."
            }
        }
        validateOptionalP3Refs("JournalEntry", journalEntries.map { Triple(it.id, it.lifeDomainId, it.goalId) }, lifeDomainIds, goalIds, errors)
        validateOptionalP3Refs("ReflectionEntry", reflectionEntries.map { Triple(it.id, it.lifeDomainId, it.goalId) }, lifeDomainIds, goalIds, errors)
        validateOptionalP3Refs("LearningItem", learningItems.map { Triple(it.id, it.lifeDomainId, it.goalId) }, lifeDomainIds, goalIds, errors)
        validateOptionalP3Refs("SkillCompetency", skillCompetencies.map { Triple(it.id, it.lifeDomainId, it.goalId) }, lifeDomainIds, goalIds, errors)

        val sanitizedTasks = tasks.mapIndexed { idx, task ->
            val domainId = task.lifeDomainId
            if (domainId != null && domainId !in lifeDomainIds) {
                warnings += "tasks[$idx] ('${task.id}') referenced unknown lifeDomainId '$domainId'; reset to null."
                task.copy(lifeDomainId = null)
            } else {
                task
            }
        }
        val sanitizedTimeBlocks = timeBlocks.mapIndexed { idx, block ->
            val domainId = block.lifeDomainId
            if (domainId != null && domainId !in lifeDomainIds) {
                warnings += "timeBlocks[$idx] ('${block.id}') referenced unknown lifeDomainId '$domainId'; reset to null."
                block.copy(lifeDomainId = null)
            } else {
                block
            }
        }
        val sanitizedActivities = actualActivities.mapIndexed { idx, activity ->
            val domainId = activity.lifeDomainId
            if (domainId != null && domainId !in lifeDomainIds) {
                warnings += "actualActivities[$idx] ('${activity.id}') referenced unknown lifeDomainId '$domainId'; reset to null."
                activity.copy(lifeDomainId = null)
            } else {
                activity
            }
        }
        val sanitizedHabits = habits.mapIndexed { idx, habit ->
            val domainId = habit.lifeDomainId
            if (domainId != null && domainId !in lifeDomainIds) {
                warnings += "habits[$idx] ('${habit.id}') referenced unknown lifeDomainId '$domainId'; reset to null."
                habit.copy(lifeDomainId = null)
            } else {
                habit
            }
        }

        val sanitizedTimeBlockSeries = timeBlockSeries.mapIndexed { idx, series ->
            var updated = series
            val tId = series.taskId
            if (tId != null && tId !in taskIds) {
                warnings += "timeBlockSeries[$idx] ('${series.id}') referenced unknown taskId '$tId'; reset to null."
                updated = updated.copy(taskId = null)
            }
            val dId = series.lifeDomainId
            if (dId != null && dId !in lifeDomainIds) {
                warnings += "timeBlockSeries[$idx] ('${series.id}') referenced unknown lifeDomainId '$dId'; reset to null."
                updated = updated.copy(lifeDomainId = null)
            }
            updated
        }

        if (errors.isNotEmpty()) {
            return BackupValidationResult.Invalid(errors)
        }

        return BackupValidationResult.Valid(
            payload = BackupPayload(
                format = BACKUP_FORMAT_ID,
                formatVersion = CURRENT_BACKUP_FORMAT_VERSION,
                exportedAt = dto.exportedAt,
                appSchemaVersion = dto.appSchemaVersion,
                timeBlocks = sanitizedTimeBlocks,
                timeBlockSeries = sanitizedTimeBlockSeries,
                events = events,
                actualActivities = sanitizedActivities,
                habits = sanitizedHabits,
                habitTargetHistories = histories,
                habitLogs = logs,
                tasks = sanitizedTasks,
                lifeVisionStatement = dto.lifeVisionStatement?.trim()?.ifBlank { null },
                lifeDomains = lifeDomains,
                personalValues = personalValues,
                goals = goals,
                milestones = milestones,
                journalEntries = journalEntries,
                reflectionEntries = reflectionEntries,
                learningItems = learningItems,
                skillCompetencies = skillCompetencies,
            ),
            migratedFromVersion = migratedFrom,
            warnings = warnings,
        )
    }

    private fun validateOptionalP3Refs(
        entityName: String,
        refs: List<Triple<String, String?, String?>>,
        lifeDomainIds: Set<String>,
        goalIds: Set<String>,
        errors: MutableList<String>,
    ) {
        refs.forEach { (id, domainId, goalId) ->
            if (domainId != null && domainId !in lifeDomainIds) {
                errors += "$entityName '$id' references missing lifeDomainId '$domainId'."
            }
            if (goalId != null && goalId !in goalIds) {
                errors += "$entityName '$id' references missing goalId '$goalId'."
            }
        }
    }

    @Serializable
    private data class BackupPayloadDto(
        val format: String,
        val formatVersion: Int,
        val exportedAt: Long,
        val appSchemaVersion: Int = 8,
        val tasks: List<TaskDto> = emptyList(),
        val timeBlocks: List<TimeBlockDto> = emptyList(),
        val timeBlockSeries: List<TimeBlockSeriesDto> = emptyList(),
        val events: List<EventDto> = emptyList(),
        val actualActivities: List<ActualActivityDto> = emptyList(),
        val habits: List<HabitDto> = emptyList(),
        val habitTargetHistories: List<HabitTargetHistoryDto> = emptyList(),
        val habitLogs: List<HabitLogDto> = emptyList(),
        val lifeVisionStatement: String? = null,
        val lifeDomains: List<LifeDomainDto> = emptyList(),
        val personalValues: List<PersonalValueDto> = emptyList(),
        val goals: List<GoalDto> = emptyList(),
        val milestones: List<MilestoneDto> = emptyList(),
        val journalEntries: List<JournalEntryDto> = emptyList(),
        val reflectionEntries: List<ReflectionEntryDto> = emptyList(),
        val learningItems: List<LearningItemDto> = emptyList(),
        val skillCompetencies: List<SkillCompetencyDto> = emptyList(),
    )

    @Serializable
    private data class TaskDto(
        val id: String,
        val title: String,
        val description: String? = null,
        val status: String = TaskStatus.NOT_STARTED.name,
        val priority: String = TaskPriority.MEDIUM.name,
        val deadlineDate: String? = null,
        val recurrencePattern: String = RecurrencePattern.NONE.name,
        val recurrenceDays: String? = null,
        val lifeDomainId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(): Task = Task(
            id = id,
            title = title.trim(),
            description = description?.trim()?.ifBlank { null },
            status = TaskStatus.valueOf(status),
            priority = TaskPriority.valueOf(priority),
            deadlineDate = deadlineDate,
            recurrencePattern = RecurrencePattern.valueOf(recurrencePattern),
            recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
            lifeDomainId = lifeDomainId?.trim()?.ifBlank { null },
            isArchived = isArchived,
            archivedAt = archivedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class TimeBlockDto(
        val id: String,
        val title: String,
        val date: String,
        val startAt: Long,
        val endAt: Long,
        val zoneId: String? = null,
        val status: String = TimeBlockStatus.PLANNED.name,
        val taskId: String? = null,
        val habitId: String? = null,
        val lifeDomainId: String? = null,
        val seriesId: String? = null,
        val seriesOccurrenceDate: String? = null,
        val note: String? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(defaultZoneId: String): TimeBlock = TimeBlock(
            id = id,
            title = title.trim(),
            date = date,
            startAt = startAt,
            endAt = endAt,
            zoneId = zoneId ?: defaultZoneId,
            status = TimeBlockStatus.valueOf(status),
            taskId = taskId,
            habitId = habitId,
            lifeDomainId = lifeDomainId?.trim()?.ifBlank { null },
            seriesId = seriesId?.trim()?.ifBlank { null },
            seriesOccurrenceDate = seriesOccurrenceDate?.trim()?.ifBlank { null },
            note = note?.trim()?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class TimeBlockSeriesDto(
        val id: String,
        val title: String,
        val startTime: String,
        val endTime: String,
        val zoneId: String = "UTC",
        val recurrencePattern: String,
        val recurrenceDays: String? = null,
        val anchorDate: String,
        val endDate: String? = null,
        val isActive: Boolean = true,
        val excludedDates: List<String> = emptyList(),
        val taskId: String? = null,
        val lifeDomainId: String? = null,
        val note: String? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(): TimeBlockSeries = TimeBlockSeries(
            id = id,
            title = title.trim(),
            startTime = startTime,
            endTime = endTime,
            zoneId = zoneId,
            recurrencePattern = RecurrencePattern.valueOf(recurrencePattern),
            recurrenceDays = recurrenceDays?.trim()?.ifBlank { null },
            anchorDate = anchorDate,
            endDate = endDate?.trim()?.ifBlank { null },
            isActive = isActive,
            excludedDates = excludedDates.mapNotNull { it.trim().ifBlank { null } }.toSortedSet(),
            taskId = taskId?.trim()?.ifBlank { null },
            lifeDomainId = lifeDomainId?.trim()?.ifBlank { null },
            note = note?.trim()?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class EventDto(
        val id: String,
        val title: String,
        val date: String,
        val startAt: Long,
        val endAt: Long,
        val zoneId: String? = null,
        val status: String = EventStatus.SCHEDULED.name,
        val location: String? = null,
        val note: String? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(defaultZoneId: String): Event = Event(
            id = id,
            title = title.trim(),
            date = date,
            startAt = startAt,
            endAt = endAt,
            zoneId = zoneId ?: defaultZoneId,
            status = EventStatus.valueOf(status),
            location = location?.trim()?.ifBlank { null },
            note = note?.trim()?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class ActualActivityDto(
        val id: String,
        val name: String,
        val date: String,
        val durationMillis: Long,
        val startAt: Long? = null,
        val endAt: Long? = null,
        val zoneId: String? = null,
        val category: String? = null,
        val note: String? = null,
        val timeBlockId: String? = null,
        val taskId: String? = null,
        val lifeDomainId: String? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(defaultZoneId: String): ActualActivity = ActualActivity(
            id = id,
            name = name.trim(),
            date = date,
            durationMillis = durationMillis,
            startAt = startAt,
            endAt = endAt,
            zoneId = zoneId ?: defaultZoneId,
            category = category?.trim()?.ifBlank { null },
            note = note?.trim()?.ifBlank { null },
            timeBlockId = timeBlockId,
            taskId = taskId,
            lifeDomainId = lifeDomainId?.trim()?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class HabitDto(
        val id: String,
        val name: String,
        val description: String? = null,
        val trackingType: String,
        val frequency: String,
        val unit: String? = null,
        val lifeDomainId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(): Habit = Habit(
            id = id,
            name = name.trim(),
            description = description?.trim()?.ifBlank { null },
            trackingType = HabitTrackingType.valueOf(trackingType),
            frequency = HabitFrequency.valueOf(frequency),
            unit = unit?.trim()?.ifBlank { null },
            lifeDomainId = lifeDomainId?.trim()?.ifBlank { null },
            isArchived = isArchived,
            archivedAt = archivedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class HabitTargetHistoryDto(
        val id: String,
        val habitId: String,
        val targetValue: Double,
        val frequency: String,
        val unit: String? = null,
        val effectiveFrom: String,
        val createdAt: Long,
    ) {
        fun toDomain(): HabitTargetHistory = HabitTargetHistory(
            id = id,
            habitId = habitId,
            targetValue = targetValue,
            frequency = HabitFrequency.valueOf(frequency),
            unit = unit?.trim()?.ifBlank { null },
            effectiveFrom = effectiveFrom,
            createdAt = createdAt,
        )
    }

    @Serializable
    private data class HabitLogDto(
        val id: String,
        val habitId: String,
        val targetHistoryId: String,
        val date: String,
        val recordedValue: Double,
        val isCompleted: Boolean,
        val note: String? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain(): HabitLog = HabitLog(
            id = id,
            habitId = habitId,
            targetHistoryId = targetHistoryId,
            date = date,
            recordedValue = recordedValue,
            isCompleted = isCompleted,
            note = note?.trim()?.ifBlank { null },
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private fun Task.toDto() = TaskDto(
        id = id,
        title = title,
        description = description,
        status = status.name,
        priority = priority.name,
        deadlineDate = deadlineDate,
        recurrencePattern = recurrencePattern.name,
        recurrenceDays = recurrenceDays,
        lifeDomainId = lifeDomainId,
        isArchived = isArchived,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun TimeBlock.toDto() = TimeBlockDto(
        id, title, date, startAt, endAt, zoneId, status.name, taskId, habitId,
        lifeDomainId, seriesId, seriesOccurrenceDate, note, createdAt, updatedAt,
    )

    private fun TimeBlockSeries.toDto() = TimeBlockSeriesDto(
        id = id,
        title = title,
        startTime = startTime,
        endTime = endTime,
        zoneId = zoneId,
        recurrencePattern = recurrencePattern.name,
        recurrenceDays = recurrenceDays,
        anchorDate = anchorDate,
        endDate = endDate,
        isActive = isActive,
        excludedDates = excludedDates.toList(),
        taskId = taskId,
        lifeDomainId = lifeDomainId,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun Event.toDto() = EventDto(
        id, title, date, startAt, endAt, zoneId, status.name, location, note, createdAt, updatedAt,
    )

    private fun ActualActivity.toDto() = ActualActivityDto(
        id, name, date, durationMillis, startAt, endAt, zoneId, category, note,
        timeBlockId, taskId, lifeDomainId, createdAt, updatedAt,
    )

    private fun Habit.toDto() = HabitDto(
        id, name, description, trackingType.name, frequency.name, unit,
        lifeDomainId, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun HabitTargetHistory.toDto() = HabitTargetHistoryDto(
        id, habitId, targetValue, frequency.name, unit, effectiveFrom, createdAt,
    )

    private fun HabitLog.toDto() = HabitLogDto(
        id, habitId, targetHistoryId, date, recordedValue, isCompleted, note, createdAt, updatedAt,
    )

    @Serializable
    private data class LifeDomainDto(
        val id: String,
        val name: String,
        val mission: String? = null,
        val description: String? = null,
        val colorToken: String? = null,
        val sortOrder: Int = 0,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = LifeDomain(
            id = id,
            name = name.trim(),
            mission = mission?.trim()?.ifBlank { null },
            description = description?.trim()?.ifBlank { null },
            colorToken = colorToken?.trim()?.ifBlank { null },
            sortOrder = sortOrder,
            isArchived = isArchived,
            archivedAt = archivedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    @Serializable
    private data class PersonalValueDto(
        val id: String,
        val title: String,
        val description: String? = null,
        val sortOrder: Int = 0,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = PersonalValue(
            id, title.trim(), description?.trim()?.ifBlank { null },
            sortOrder, isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class GoalDto(
        val id: String,
        val title: String,
        val description: String? = null,
        val lifeDomainId: String? = null,
        val targetDate: String? = null,
        val status: String = GoalStatus.ACTIVE.name,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = Goal(
            id, title.trim(), description?.trim()?.ifBlank { null }, lifeDomainId, targetDate,
            GoalStatus.valueOf(status), isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class MilestoneDto(
        val id: String,
        val goalId: String,
        val title: String,
        val targetDate: String? = null,
        val isCompleted: Boolean = false,
        val completedAt: Long? = null,
        val sortOrder: Int = 0,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = Milestone(
            id, goalId, title.trim(), targetDate, isCompleted, completedAt, sortOrder, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class JournalEntryDto(
        val id: String,
        val date: String,
        val title: String? = null,
        val content: String,
        val moodTag: String? = null,
        val lifeDomainId: String? = null,
        val goalId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = JournalEntry(
            id, date, title?.trim()?.ifBlank { null }, content.trim(), moodTag?.trim()?.ifBlank { null },
            lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class ReflectionEntryDto(
        val id: String,
        val date: String,
        val templateType: String,
        val title: String,
        val promptsSummary: String,
        val responseContent: String,
        val lifeDomainId: String? = null,
        val goalId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = ReflectionEntry(
            id, date, ReflectionTemplateType.valueOf(templateType), title.trim(),
            promptsSummary.trim(), responseContent.trim(), lifeDomainId, goalId,
            isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class LearningItemDto(
        val id: String,
        val topic: String,
        val resourceReference: String? = null,
        val notes: String? = null,
        val status: String = LearningStatus.TO_LEARN.name,
        val progressPercent: Int = 0,
        val lifeDomainId: String? = null,
        val goalId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = LearningItem(
            id, topic.trim(), resourceReference?.trim()?.ifBlank { null }, notes?.trim()?.ifBlank { null },
            LearningStatus.valueOf(status), progressPercent, lifeDomainId, goalId,
            isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    @Serializable
    private data class SkillCompetencyDto(
        val id: String,
        val name: String,
        val level: String = SkillProficiencyLevel.BEGINNER.name,
        val practiceNotes: String? = null,
        val lifeDomainId: String? = null,
        val goalId: String? = null,
        val isArchived: Boolean = false,
        val archivedAt: Long? = null,
        val createdAt: Long,
        val updatedAt: Long,
    ) {
        fun toDomain() = SkillCompetency(
            id, name.trim(), SkillProficiencyLevel.valueOf(level), practiceNotes?.trim()?.ifBlank { null },
            lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
        )
    }

    private fun LifeDomain.toDto() = LifeDomainDto(
        id = id,
        name = name,
        mission = mission,
        description = description,
        colorToken = colorToken,
        sortOrder = sortOrder,
        isArchived = isArchived,
        archivedAt = archivedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun PersonalValue.toDto() = PersonalValueDto(
        id, title, description, sortOrder, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun Goal.toDto() = GoalDto(
        id, title, description, lifeDomainId, targetDate, status.name, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun Milestone.toDto() = MilestoneDto(
        id, goalId, title, targetDate, isCompleted, completedAt, sortOrder, createdAt, updatedAt,
    )

    private fun JournalEntry.toDto() = JournalEntryDto(
        id, date, title, content, moodTag, lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun ReflectionEntry.toDto() = ReflectionEntryDto(
        id, date, templateType.name, title, promptsSummary, responseContent,
        lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun LearningItem.toDto() = LearningItemDto(
        id, topic, resourceReference, notes, status.name, progressPercent,
        lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
    )

    private fun SkillCompetency.toDto() = SkillCompetencyDto(
        id, name, level.name, practiceNotes, lifeDomainId, goalId, isArchived, archivedAt, createdAt, updatedAt,
    )

    private companion object {
        val KNOWN_ROOT_KEYS = setOf(
            "format",
            "formatVersion",
            "exportedAt",
            "appSchemaVersion",
            "tasks",
            "timeBlocks",
            "timeBlockSeries",
            "events",
            "actualActivities",
            "habits",
            "habitTargetHistories",
            "habitLogs",
            "lifeVisionStatement",
            "lifeDomains",
            "personalValues",
            "goals",
            "milestones",
            "journalEntries",
            "reflectionEntries",
            "learningItems",
            "skillCompetencies",
        )
        val KNOWN_TASK_KEYS = setOf(
            "id", "title", "description", "status", "priority", "deadlineDate",
            "recurrencePattern", "recurrenceDays", "lifeDomainId",
            "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_TIME_BLOCK_KEYS = setOf(
            "id", "title", "date", "startAt", "endAt", "zoneId", "status",
            "taskId", "habitId", "lifeDomainId", "seriesId", "seriesOccurrenceDate", "note", "createdAt", "updatedAt",
        )
        val KNOWN_TIME_BLOCK_SERIES_KEYS = setOf(
            "id", "title", "startTime", "endTime", "zoneId", "recurrencePattern", "recurrenceDays",
            "anchorDate", "endDate", "isActive", "excludedDates", "taskId", "lifeDomainId",
            "note", "createdAt", "updatedAt",
        )
        val KNOWN_EVENT_KEYS = setOf(
            "id", "title", "date", "startAt", "endAt", "zoneId", "status",
            "location", "note", "createdAt", "updatedAt",
        )
        val KNOWN_ACTIVITY_KEYS = setOf(
            "id", "name", "date", "durationMillis", "startAt", "endAt", "zoneId",
            "category", "note", "timeBlockId", "taskId", "lifeDomainId", "createdAt", "updatedAt",
        )
        val KNOWN_HABIT_KEYS = setOf(
            "id", "name", "description", "trackingType", "frequency", "unit",
            "lifeDomainId", "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_HABIT_TARGET_KEYS = setOf(
            "id", "habitId", "targetValue", "frequency", "unit", "effectiveFrom", "createdAt",
        )
        val KNOWN_HABIT_LOG_KEYS = setOf(
            "id", "habitId", "targetHistoryId", "date", "recordedValue",
            "isCompleted", "note", "createdAt", "updatedAt",
        )
        val KNOWN_LIFE_DOMAIN_KEYS = setOf(
            "id", "name", "mission", "description", "colorToken", "sortOrder",
            "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_PERSONAL_VALUE_KEYS = setOf(
            "id", "title", "description", "sortOrder", "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_GOAL_KEYS = setOf(
            "id", "title", "description", "lifeDomainId", "targetDate", "status",
            "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_MILESTONE_KEYS = setOf(
            "id", "goalId", "title", "targetDate", "isCompleted", "completedAt",
            "sortOrder", "createdAt", "updatedAt",
        )
        val KNOWN_JOURNAL_KEYS = setOf(
            "id", "date", "title", "content", "moodTag", "lifeDomainId", "goalId",
            "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_REFLECTION_KEYS = setOf(
            "id", "date", "templateType", "title", "promptsSummary", "responseContent",
            "lifeDomainId", "goalId", "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_LEARNING_KEYS = setOf(
            "id", "topic", "resourceReference", "notes", "status", "progressPercent",
            "lifeDomainId", "goalId", "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
        val KNOWN_SKILL_KEYS = setOf(
            "id", "name", "level", "practiceNotes", "lifeDomainId", "goalId",
            "isArchived", "archivedAt", "createdAt", "updatedAt",
        )
    }
}
