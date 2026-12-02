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
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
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
import com.personalos.domain.model.growth.SuggestedLifeDomains
import com.personalos.domain.model.template.StarterTemplates
import com.personalos.domain.model.template.TemplateHabitDef
import com.personalos.domain.model.template.TemplateLifeDomainDef
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateTaskDef
import com.personalos.domain.model.template.TemplateTimeBlockDef
import com.personalos.domain.model.template.TemplateValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndTemplateValidationTest {
    private val backupCodec = BackupJsonCodec()
    private val templateCodec = TemplateJsonCodec()

    @Test
    fun backupRoundTrip_validCurrentFormatPreservesAllEntities() {
        val payload = sampleBackupPayload()
        val json = backupCodec.encode(payload)
        val result = backupCodec.decodeAndValidate(json)

        assertTrue(result is BackupValidationResult.Valid)
        val valid = result as BackupValidationResult.Valid
        assertEquals(payload.copy(formatVersion = 1), valid.payload)
        assertTrue(valid.warnings.isEmpty())
    }

    @Test
    fun backupValidation_rejectsUnsupportedFutureVersionAndLegacyMigratesCleanly() {
        val futureJson = """
            {
              "format": "personal_os_backup",
              "formatVersion": 99,
              "exportedAt": 1000
            }
        """.trimIndent()
        val futureResult = backupCodec.decodeAndValidate(futureJson)
        assertTrue(futureResult is BackupValidationResult.Invalid)
        assertTrue((futureResult as BackupValidationResult.Invalid).errors.first().contains("Unsupported future"))

        val legacyV0Json = """
            {
              "format": "personal_os_backup",
              "formatVersion": 0,
              "exportedAt": 1000,
              "timeBlocks": [
                {
                  "id": "tb-v0",
                  "title": "Legacy Block",
                  "date": "2026-11-17",
                  "startAt": 1000,
                  "endAt": 2000,
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ]
            }
        """.trimIndent()
        val legacyResult = backupCodec.decodeAndValidate(legacyV0Json)
        assertTrue(legacyResult is BackupValidationResult.Valid)
        val validLegacy = legacyResult as BackupValidationResult.Valid
        assertEquals(0, validLegacy.migratedFromVersion)
        assertEquals("UTC", validLegacy.payload.timeBlocks.first().zoneId)
    }

    @Test
    fun backupValidation_rejectsMissingFieldsDuplicatesInvalidRefsAndTemplateFormat() {
        // Template format passed as backup
        val wrongFormat = templateCodec.encode(
            TemplatePayload(templateName = "Morning", tasks = listOf(TemplateTaskDef(title = "Task 1"))),
        )
        assertTrue(backupCodec.decodeAndValidate(wrongFormat) is BackupValidationResult.Invalid)

        // Missing exportedAt
        assertTrue(
            backupCodec.decodeAndValidate("""{"format":"personal_os_backup","formatVersion":1}""")
                is BackupValidationResult.Invalid,
        )

        // Duplicate Task IDs
        val base = sampleBackupPayload()
        val dupTasks = backupCodec.encode(base.copy(tasks = base.tasks + base.tasks.first()))
        val dupResult = backupCodec.decodeAndValidate(dupTasks)
        assertTrue(dupResult is BackupValidationResult.Invalid)
        assertTrue((dupResult as BackupValidationResult.Invalid).errors.any { it.contains("Duplicate Task id") })

        // Broken TimeBlock -> Task foreign key reference
        val brokenRef = backupCodec.encode(
            base.copy(
                timeBlocks = listOf(base.timeBlocks.first().copy(taskId = "non-existent-task")),
            ),
        )
        val brokenRefResult = backupCodec.decodeAndValidate(brokenRef)
        assertTrue(brokenRefResult is BackupValidationResult.Invalid)
        assertTrue((brokenRefResult as BackupValidationResult.Invalid).errors.any { it.contains("missing taskId") })
    }

    @Test
    fun templateValidation_surfacesUnsupportedFieldsAsWarningsAndRejectsInvalidInput() {
        val validTemplateWithExtras = """
            {
              "format": "personal_os_template",
              "formatVersion": 1,
              "templateName": "Balanced Week",
              "experimentalTag": "alpha",
              "habits": [
                {
                  "id": "tpl-hab-1",
                  "name": "Deep Reading",
                  "trackingType": "DURATION",
                  "frequency": "DAILY",
                  "targetValue": 30.0,
                  "unit": "min",
                  "extraHabitColor": "blue"
                }
              ],
              "tasks": [
                {
                  "id": "tpl-task-1",
                  "title": "Plan Sunday Review",
                  "priority": "HIGH"
                }
              ]
            }
        """.trimIndent()

        val result = templateCodec.decodeAndValidate(validTemplateWithExtras)
        assertTrue(result is TemplateValidationResult.Valid)
        val valid = result as TemplateValidationResult.Valid
        assertEquals("Balanced Week", valid.payload.templateName)
        assertEquals(2, valid.warnings.size)
        assertTrue(valid.warnings.any { it.contains("experimentalTag") })
        assertTrue(valid.warnings.any { it.contains("extraHabitColor") })

        // Future template version rejected
        val futureTemplate = """
            {"format":"personal_os_template","formatVersion":2,"templateName":"Future"}
        """.trimIndent()
        assertTrue(templateCodec.decodeAndValidate(futureTemplate) is TemplateValidationResult.Invalid)

        // Backup JSON passed to template importer rejected
        val backupJson = backupCodec.encode(sampleBackupPayload())
        assertTrue(templateCodec.decodeAndValidate(backupJson) is TemplateValidationResult.Invalid)

        // Duplicate IDs inside template rejected
        val duplicateTemplate = templateCodec.encode(
            TemplatePayload(
                templateName = "Dup",
                habits = listOf(
                    TemplateHabitDef(
                        id = "dup-1",
                        name = "Habit A",
                        trackingType = HabitTrackingType.BINARY,
                        frequency = HabitFrequency.DAILY,
                        targetValue = 1.0,
                    ),
                    TemplateHabitDef(
                        id = "dup-1",
                        name = "Habit B",
                        trackingType = HabitTrackingType.BINARY,
                        frequency = HabitFrequency.DAILY,
                        targetValue = 1.0,
                    ),
                ),
            ),
        )
        assertTrue(templateCodec.decodeAndValidate(duplicateTemplate) is TemplateValidationResult.Invalid)
    }

    @Test
    fun backupAndTemplateWithP3GrowthEntities_roundTripAndValidateRefs() {
        val domain = LifeDomain(
            id = "dom-1",
            name = "Physical & Mental Wellbeing",
            mission = "Sustain vitality over decades",
            description = "Sleep, nutrition, movement, and mental balance",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val goal = Goal(
            id = "goal-1",
            title = "Run 5K",
            lifeDomainId = "dom-1",
            status = GoalStatus.ACTIVE,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val milestone = Milestone(
            id = "ms-1",
            goalId = "goal-1",
            title = "Complete 3K",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val payload = sampleBackupPayload().copy(
            lifeVisionStatement = "Live with clarity and curiosity",
            lifeDomains = listOf(domain),
            personalValues = listOf(PersonalValue("val-1", "Calm Consistency", createdAt = 1_000L, updatedAt = 1_000L)),
            goals = listOf(goal),
            milestones = listOf(milestone),
            journalEntries = listOf(
                JournalEntry("j-1", "2026-11-17", "Note", "Calm morning", lifeDomainId = "dom-1", goalId = "goal-1", createdAt = 1_000L, updatedAt = 1_000L),
            ),
            reflectionEntries = listOf(
                ReflectionEntry("r-1", "2026-11-17", ReflectionTemplateType.DAILY_REFLECTION, "Daily", responseContent = "Good focus", lifeDomainId = "dom-1", createdAt = 1_000L, updatedAt = 1_000L),
            ),
            learningItems = listOf(
                LearningItem("l-1", "Compose Testing", status = LearningStatus.IN_PROGRESS, progressPercent = 60, lifeDomainId = "dom-1", goalId = "goal-1", createdAt = 1_000L, updatedAt = 1_000L),
            ),
            skillCompetencies = listOf(
                SkillCompetency("s-1", "Kotlin", level = SkillProficiencyLevel.PROFICIENT, lifeDomainId = "dom-1", createdAt = 1_000L, updatedAt = 1_000L),
            ),
        )
        val encoded = backupCodec.encode(payload)
        val decoded = backupCodec.decodeAndValidate(encoded)
        assertTrue(decoded is BackupValidationResult.Valid)
        assertEquals(payload, (decoded as BackupValidationResult.Valid).payload)

        // Broken milestone goalId rejected
        val brokenMilestoneJson = backupCodec.encode(
            payload.copy(milestones = listOf(milestone.copy(goalId = "missing-goal"))),
        )
        assertTrue(backupCodec.decodeAndValidate(brokenMilestoneJson) is BackupValidationResult.Invalid)

        // Template LifeDomains round-trip with separate mission and description
        val tpl = TemplatePayload(
            templateName = "Starter Life Domains",
            lifeDomains = listOf(
                TemplateLifeDomainDef(
                    name = "Career & Professional",
                    mission = "Build calm high-impact software",
                    description = "Work, roles, and creative projects",
                ),
            ),
        )
        val tplResult = templateCodec.decodeAndValidate(templateCodec.encode(tpl))
        assertTrue(tplResult is TemplateValidationResult.Valid)
        val decodedDomain = (tplResult as TemplateValidationResult.Valid).payload.lifeDomains.single()
        assertEquals("Build calm high-impact software", decodedDomain.mission)
        assertEquals("Work, roles, and creative projects", decodedDomain.description)

        // Legacy v6 backup JSON without 'mission' remains compatible
        val legacyV6BackupJson = """
            {
              "format": "personal_os_backup",
              "formatVersion": 1,
              "exportedAt": 10000,
              "appSchemaVersion": 6,
              "lifeDomains": [
                {
                  "id": "dom-legacy",
                  "name": "Career & Professional",
                  "description": "Work scope",
                  "sortOrder": 0,
                  "isArchived": false,
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ]
            }
        """.trimIndent()
        val legacyResult = backupCodec.decodeAndValidate(legacyV6BackupJson)
        assertTrue(legacyResult is BackupValidationResult.Valid)
        val legacyValid = legacyResult as BackupValidationResult.Valid
        assertEquals(emptyList<String>(), legacyValid.warnings)
        assertEquals(null, legacyValid.payload.lifeDomains.single().mission)
        assertEquals("Work scope", legacyValid.payload.lifeDomains.single().description)
    }

    @Test
    fun starterTemplatesAndTimeBlocksGoalsValidation_roundTripCleanlyAndRejectInvalidTimeRange() {
        StarterTemplates.all.forEach { preset ->
            val encoded = templateCodec.encode(preset)
            val decoded = templateCodec.decodeAndValidate(encoded)
            assertTrue("Expected ${preset.templateName} to validate", decoded is TemplateValidationResult.Valid)
            val valid = decoded as TemplateValidationResult.Valid
            assertEquals(preset.timeBlocks.size, valid.payload.timeBlocks.size)
            assertEquals(preset.goals.size, valid.payload.goals.size)
            assertTrue(
                valid.payload.lifeDomains.all {
                    it.name in SuggestedLifeDomains.NAMES &&
                        it.mission == null &&
                        it.description == null
                },
            )
            assertEquals(emptyList<String>(), valid.warnings)
        }

        val invalidTimeBlockTemplate = templateCodec.encode(
            TemplatePayload(
                templateName = "Bad Block",
                timeBlocks = listOf(
                    TemplateTimeBlockDef(
                        title = "Invalid Range",
                        startTime = "14:00",
                        endTime = "13:00",
                    ),
                ),
            ),
        )
        assertTrue(templateCodec.decodeAndValidate(invalidTimeBlockTemplate) is TemplateValidationResult.Invalid)

        val recurringTemplateJson = """
            {
              "format": "personal_os_template",
              "formatVersion": 1,
              "templateName": "Recurring Sprint",
              "tasks": [
                {
                  "id": "t-1",
                  "title": "Daily Triage",
                  "priority": "MEDIUM",
                  "recurrence": "WEEKDAYS"
                }
              ],
              "timeBlocks": [
                {
                  "id": "tb-1",
                  "title": "Deep Work",
                  "startTime": "09:00",
                  "endTime": "10:30",
                  "dayOffset": 0,
                  "recurrence": "WEEKDAYS",
                  "repeatCount": 3,
                  "daysOfWeek": ["MON", "WED", "FRI"],
                  "taskId": "t-1"
                }
              ]
            }
        """.trimIndent()
        val recValid = templateCodec.decodeAndValidate(recurringTemplateJson) as TemplateValidationResult.Valid
        assertEquals(RecurrencePattern.WEEKDAYS, recValid.payload.tasks.single().recurrence)
        assertEquals(RecurrencePattern.WEEKDAYS, recValid.payload.timeBlocks.single().recurrence)
        assertEquals(3, recValid.payload.timeBlocks.single().repeatCount)
        assertEquals(listOf("MON", "WED", "FRI"), recValid.payload.timeBlocks.single().daysOfWeek)
        assertEquals(emptyList<String>(), recValid.warnings)

        val invalidDaysJson = """
            {
              "format": "personal_os_template",
              "formatVersion": 1,
              "templateName": "Invalid Days",
              "timeBlocks": [
                {
                  "title": "Focus",
                  "startTime": "09:00",
                  "endTime": "10:00",
                  "daysOfWeek": ["FUNDAY"]
                }
              ]
            }
        """.trimIndent()
        assertTrue(templateCodec.decodeAndValidate(invalidDaysJson) is TemplateValidationResult.Invalid)
    }

    private fun sampleBackupPayload(): BackupPayload = BackupPayload(
        exportedAt = 10_000L,
        tasks = listOf(
            Task(
                id = "task-1",
                title = "Ship MVP",
                status = TaskStatus.IN_PROGRESS,
                priority = TaskPriority.HIGH,
                createdAt = 1_000L,
                updatedAt = 2_000L,
            ),
        ),
        timeBlocks = listOf(
            TimeBlock(
                id = "tb-1",
                title = "Coding",
                date = "2026-11-17",
                startAt = 1_000L,
                endAt = 5_000L,
                zoneId = "Asia/Makassar",
                status = TimeBlockStatus.COMPLETED,
                taskId = "task-1",
                createdAt = 1_000L,
                updatedAt = 5_000L,
            ),
        ),
        events = listOf(
            Event(
                id = "ev-1",
                title = "Sync",
                date = "2026-11-17",
                startAt = 6_000L,
                endAt = 9_000L,
                zoneId = "Asia/Makassar",
                status = EventStatus.SCHEDULED,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        ),
        actualActivities = listOf(
            ActualActivity(
                id = "act-1",
                name = "Coding",
                date = "2026-11-17",
                durationMillis = 4_000L,
                startAt = 1_000L,
                endAt = 5_000L,
                zoneId = "Asia/Makassar",
                timeBlockId = "tb-1",
                taskId = "task-1",
                createdAt = 5_000L,
                updatedAt = 5_000L,
            ),
        ),
        habits = listOf(
            Habit(
                id = "hab-1",
                name = "Water",
                trackingType = HabitTrackingType.QUANTITY,
                frequency = HabitFrequency.DAILY,
                unit = "glasses",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        ),
        habitTargetHistories = listOf(
            HabitTargetHistory(
                id = "th-1",
                habitId = "hab-1",
                targetValue = 8.0,
                frequency = HabitFrequency.DAILY,
                unit = "glasses",
                effectiveFrom = "2026-11-17",
                createdAt = 1_000L,
            ),
        ),
        habitLogs = listOf(
            HabitLog(
                id = "hl-1",
                habitId = "hab-1",
                targetHistoryId = "th-1",
                date = "2026-11-17",
                recordedValue = 8.0,
                isCompleted = true,
                createdAt = 2_000L,
                updatedAt = 2_000L,
            ),
        ),
    )

    @Test
    fun backupV8_decodesOnV9_andSanitizesUnknownLifeDomainRefsWithWarnings() {
        val v8Json = """
            {
              "format": "personal_os_backup",
              "formatVersion": 1,
              "exportedAt": 10000,
              "appSchemaVersion": 8,
              "lifeDomains": [
                {
                  "id": "dom-valid",
                  "name": "Physical & Mental Wellbeing",
                  "mission": "Build strength",
                  "sortOrder": 0,
                  "isArchived": false,
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ],
              "tasks": [
                {
                  "id": "task-v8",
                  "title": "Legacy Task",
                  "status": "NOT_STARTED",
                  "priority": "HIGH",
                  "recurrencePattern": "NONE",
                  "isArchived": false,
                  "createdAt": 1000,
                  "updatedAt": 1000
                },
                {
                  "id": "task-bad-ref",
                  "title": "Bad Ref Task",
                  "status": "NOT_STARTED",
                  "priority": "MEDIUM",
                  "recurrencePattern": "NONE",
                  "lifeDomainId": "dom-missing",
                  "isArchived": false,
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ],
              "timeBlocks": [
                {
                  "id": "tb-bad-ref",
                  "title": "Bad Ref Block",
                  "date": "2026-11-22",
                  "startAt": 1000,
                  "endAt": 2000,
                  "zoneId": "Asia/Makassar",
                  "status": "PLANNED",
                  "lifeDomainId": "dom-missing",
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ],
              "actualActivities": [
                {
                  "id": "act-valid-ref",
                  "name": "Good Run",
                  "date": "2026-11-22",
                  "durationMillis": 1800000,
                  "zoneId": "Asia/Makassar",
                  "lifeDomainId": "dom-valid",
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ],
              "habits": [
                {
                  "id": "hab-bad-ref",
                  "name": "Hydrate",
                  "trackingType": "BINARY",
                  "frequency": "DAILY",
                  "lifeDomainId": "dom-missing",
                  "isArchived": false,
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ]
            }
        """.trimIndent()

        val result = backupCodec.decodeAndValidate(v8Json)
        assertTrue(result is BackupValidationResult.Valid)
        val valid = result as BackupValidationResult.Valid
        assertEquals(null, valid.payload.tasks.first { it.id == "task-v8" }.lifeDomainId)
        assertEquals(null, valid.payload.tasks.first { it.id == "task-bad-ref" }.lifeDomainId)
        assertEquals(null, valid.payload.timeBlocks.single().lifeDomainId)
        assertEquals("dom-valid", valid.payload.actualActivities.single().lifeDomainId)
        assertEquals(null, valid.payload.habits.single().lifeDomainId)
        assertTrue(valid.warnings.any { it.contains("tasks[1]") && it.contains("dom-missing") })
        assertTrue(valid.warnings.any { it.contains("timeBlocks[0]") && it.contains("dom-missing") })
        assertTrue(valid.warnings.any { it.contains("habits[0]") && it.contains("dom-missing") })
    }

    @Test
    fun backupV10_preservesTimeBlockSeriesExcludedDatesAndSanitizesBrokenRefs() {
        val series = com.personalos.domain.model.TimeBlockSeries(
            id = "ser-1",
            title = "Upper Body Workout",
            startTime = "07:00",
            endTime = "08:00",
            zoneId = "UTC",
            recurrencePattern = RecurrencePattern.CUSTOM_DAYS,
            recurrenceDays = "MON,WED,FRI",
            anchorDate = "2026-11-16",
            endDate = "2026-12-31",
            isActive = true,
            excludedDates = setOf("2026-11-25"),
            taskId = "missing-task",
            lifeDomainId = "missing-dom",
            note = "Push-up 4x12",
            createdAt = 1000L,
            updatedAt = 2000L,
        )
        val block = com.personalos.domain.model.TimeBlock(
            id = "tb-ser-1",
            title = "Upper Body Workout",
            date = "2026-11-17",
            startAt = 1_000_000L,
            endAt = 1_060_000L,
            zoneId = "UTC",
            seriesId = "ser-1",
            seriesOccurrenceDate = "2026-11-16",
            createdAt = 1000L,
            updatedAt = 2000L,
        )
        val payload = BackupPayload(
            exportedAt = 5000L,
            appSchemaVersion = 10,
            timeBlocks = listOf(block),
            timeBlockSeries = listOf(series),
        )
        val raw = backupCodec.encode(payload)
        val result = backupCodec.decodeAndValidate(raw)
        assertTrue(result is BackupValidationResult.Valid)
        val valid = result as BackupValidationResult.Valid
        assertEquals(10, valid.payload.appSchemaVersion)
        assertEquals("2026-11-16", valid.payload.timeBlocks.single().seriesOccurrenceDate)
        val decodedSeries = valid.payload.timeBlockSeries.single()
        assertEquals("MON,WED,FRI", decodedSeries.recurrenceDays)
        assertEquals(setOf("2026-11-25"), decodedSeries.excludedDates)
        assertEquals(null, decodedSeries.taskId)
        assertEquals(null, decodedSeries.lifeDomainId)
        assertTrue(valid.warnings.any { it.contains("timeBlockSeries[0]") && it.contains("missing-task") })
        assertTrue(valid.warnings.any { it.contains("timeBlockSeries[0]") && it.contains("missing-dom") })
    }
}
