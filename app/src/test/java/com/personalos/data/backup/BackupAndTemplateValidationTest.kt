package com.personalos.data.backup

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.template.TemplateHabitDef
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateTaskDef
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
}
