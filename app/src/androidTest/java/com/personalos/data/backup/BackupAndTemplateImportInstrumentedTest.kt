package com.personalos.data.backup

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.core.common.TimeProvider
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.HabitEntity
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.local.entity.HabitTargetHistoryEntity
import com.personalos.data.local.entity.TaskEntity
import com.personalos.data.local.entity.TimeBlockEntity
import com.personalos.data.repository.BackupRestoreRepositoryImpl
import com.personalos.data.repository.TaskRepositoryImpl
import com.personalos.data.repository.TemplateImportRepositoryImpl
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.StarterTemplates
import com.personalos.domain.model.template.TemplateHabitDef
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateTaskDef
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupAndTemplateImportInstrumentedTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var backupRepo: BackupRestoreRepositoryImpl
    private lateinit var templateRepo: TemplateImportRepositoryImpl
    private val templateCodec = TemplateJsonCodec()

    private val fakeTimeProvider = object : TimeProvider {
        override fun nowMillis(): Long = 50_000L
        override fun todayIsoDate(): String = "2026-11-17"
        override fun currentZoneId(): String = "Asia/Makassar"
    }

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PersonalOSDatabase::class.java,
        )
            .allowMainThreadQueries()
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                },
            )
            .build()

        backupRepo = BackupRestoreRepositoryImpl(
            database = database,
            appMetadataDao = database.appMetadataDao(),
            taskDao = database.taskDao(),
            timeBlockDao = database.timeBlockDao(),
            timeBlockSeriesDao = database.timeBlockSeriesDao(),
            eventDao = database.eventDao(),
            actualActivityDao = database.actualActivityDao(),
            habitDao = database.habitDao(),
            p3GrowthDao = database.p3GrowthDao(),
            backupJsonCodec = BackupJsonCodec(),
            timeProvider = fakeTimeProvider,
        )
        templateRepo = TemplateImportRepositoryImpl(
            database = database,
            habitDao = database.habitDao(),
            taskDao = database.taskDao(),
            p3GrowthDao = database.p3GrowthDao(),
            templateJsonCodec = templateCodec,
            timeProvider = fakeTimeProvider,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun backupExportAndConfirmedRestore_reconstitutesDataAndSavesPreRestoreSafetyCopy() = runTest {
        seedSampleDatabase()
        val exportedJson = backupRepo.exportBackupJson()

        // Wipe and create different local state
        database.habitDao().deleteAllLogs()
        database.habitDao().deleteAllTargetHistories()
        database.habitDao().deleteAllHabits()
        database.timeBlockDao().deleteAll()
        database.taskDao().deleteAll()
        database.taskDao().upsert(
            TaskEntity(
                id = "temp-task",
                title = "Temporary",
                description = null,
                status = "NOT_STARTED",
                priority = "LOW",
                deadlineDate = null,
                isArchived = false,
                archivedAt = null,
                createdAt = 2_000L,
                updatedAt = 2_000L,
            ),
        )

        // Unconfirmed restore must fail without touching temporary state
        var unconfirmedRejected = false
        try {
            backupRepo.restoreFromBackupJson(exportedJson, confirmedDestructiveReplace = false)
        } catch (_: IllegalStateException) {
            unconfirmedRejected = true
        }
        assertTrue(unconfirmedRejected)
        assertNotNull(database.taskDao().getById("temp-task"))

        // Confirmed restore reconstitutes original records and preserves pre-restore safety snapshot
        val result = backupRepo.restoreFromBackupJson(exportedJson, confirmedDestructiveReplace = true)
        assertEquals(1, result.restoredCounts["tasks"])
        assertEquals(1, result.restoredCounts["timeBlocks"])
        assertEquals(1, result.restoredCounts["habits"])
        assertEquals(1, result.restoredCounts["habitLogs"])
        assertNotNull(database.taskDao().getById("task-1"))
        assertNotNull(database.appMetadataDao().getByKey("last_pre_restore_safety_backup"))
    }

    @Test
    fun invalidBackupRestore_doesNotOverwriteExistingData() = runTest {
        seedSampleDatabase()
        val invalidJson = """
            {
              "format": "personal_os_backup",
              "formatVersion": 1,
              "exportedAt": 1000,
              "timeBlocks": [
                {
                  "id": "tb-broken",
                  "title": "Orphan",
                  "date": "2026-11-17",
                  "startAt": 1000,
                  "endAt": 2000,
                  "zoneId": "UTC",
                  "taskId": "missing-task-id",
                  "createdAt": 1000,
                  "updatedAt": 1000
                }
              ]
            }
        """.trimIndent()

        var failed = false
        try {
            backupRepo.restoreFromBackupJson(invalidJson, confirmedDestructiveReplace = true)
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue(failed)
        // Original records remain completely intact
        assertEquals("Original Task", database.taskDao().getById("task-1")?.title)
        assertEquals(1, database.habitDao().getAllHabits().size)
    }

    @Test
    fun templateImport_previewsConflictsAndMergesWithoutSilentOverwrite() = runTest {
        seedSampleDatabase()
        val templateJson = templateCodec.encode(
            TemplatePayload(
                templateName = "Wellness Pack",
                habits = listOf(
                    TemplateHabitDef(
                        name = "Morning Run", // conflicts with existing habit name
                        trackingType = HabitTrackingType.BINARY,
                        frequency = HabitFrequency.DAILY,
                        targetValue = 1.0,
                    ),
                    TemplateHabitDef(
                        name = "Evening Stretch",
                        trackingType = HabitTrackingType.DURATION,
                        frequency = HabitFrequency.DAILY,
                        targetValue = 15.0,
                        unit = "min",
                    ),
                ),
                tasks = listOf(
                    TemplateTaskDef(
                        id = "task-1", // conflicts with existing task ID
                        title = "Overwrite Attempt",
                        priority = TaskPriority.HIGH,
                    ),
                ),
            ),
        )

        val preview = templateRepo.previewTemplateImport(templateJson)
        assertEquals(2, preview.conflicts.size)

        // SKIP_CONFLICTS skips colliding Habit & Task, adds only Evening Stretch
        val skipResult = templateRepo.applyTemplateImport(
            templateJson,
            ImportConflictStrategy.SKIP_CONFLICTS,
        )
        assertEquals(1, skipResult.importedHabitsCount)
        assertEquals(0, skipResult.importedTasksCount)
        assertEquals(2, skipResult.skippedConflictsCount)
        assertEquals("Original Task", database.taskDao().getById("task-1")?.title)

        // IMPORT_AS_NEW keeps original records intact and creates imported copies
        val importNewResult = templateRepo.applyTemplateImport(
            templateJson,
            ImportConflictStrategy.IMPORT_AS_NEW,
        )
        assertEquals(2, importNewResult.importedHabitsCount)
        assertEquals(1, importNewResult.importedTasksCount)
        assertEquals("Original Task", database.taskDao().getById("task-1")?.title)
        assertEquals(2, database.taskDao().getAll().size)
    }

    @Test
    fun templateImport_createsLinkedTimeBlocksAndGoalsWithMilestones() = runTest {
        val rawJson = templateRepo.encodeTemplateJson(StarterTemplates.deepWorkMakerDay)

        val preview = templateRepo.previewTemplateImport(rawJson)
        assertEquals(3, preview.proposedTimeBlocksCount)
        assertEquals(2, preview.proposedTasksCount)
        assertEquals(2, preview.proposedHabitsCount)
        assertEquals(1, preview.proposedGoalsCount)
        assertEquals(3, preview.proposedMilestonesCount)
        assertEquals(1, preview.proposedLifeDomainsCount)

        val applied = templateRepo.applyTemplateImport(rawJson, ImportConflictStrategy.SKIP_CONFLICTS)
        assertEquals(3, applied.importedTimeBlocksCount)
        assertEquals(2, applied.importedTasksCount)
        assertEquals(2, applied.importedHabitsCount)
        assertEquals(1, applied.importedGoalsCount)
        assertEquals(3, applied.importedMilestonesCount)
        assertEquals(1, applied.importedLifeDomainsCount)
        assertEquals(0, applied.skippedConflictsCount)

        val blocks = database.timeBlockDao().getAll()
        assertEquals(3, blocks.size)
        assertTrue(blocks.all { it.date == "2026-11-17" })
        assertEquals("tpl-dw-task-spec", blocks.first().taskId)
        assertEquals("tpl-dw-hab-focus", blocks.first().habitId)

        val goals = database.p3GrowthDao().getAllGoals()
        assertEquals(1, goals.size)
        assertEquals("tpl-dw-dom-work", goals.first().lifeDomainId)
        assertEquals("2026-12-01", goals.first().targetDate)
        assertEquals(3, database.p3GrowthDao().getAllMilestones().size)

        // Enrich existing LifeDomain mission & description in place without creating duplicates
        val enrichJson = """
            {
              "format": "personal_os_template",
              "formatVersion": 1,
              "templateName": "Domain Enrichment",
              "lifeDomains": [
                {
                  "name": "Career & Professional",
                  "mission": "Craft dependable software with steady focus",
                  "description": "Engineering craft, communication, and role growth"
                }
              ]
            }
        """.trimIndent()
        val enriched = templateRepo.applyTemplateImport(enrichJson, ImportConflictStrategy.SKIP_CONFLICTS)
        assertEquals(1, enriched.importedLifeDomainsCount)
        assertEquals(0, enriched.skippedConflictsCount)
        val domainsAfterEnrich = database.p3GrowthDao().getAllLifeDomains()
        assertEquals(1, domainsAfterEnrich.size)
        assertEquals("Craft dependable software with steady focus", domainsAfterEnrich.single().mission)
        assertEquals("Engineering craft, communication, and role growth", domainsAfterEnrich.single().description)

        // Second replay with null mission/description skips duplicate entities cleanly without overwriting mission/description
        val replay = templateRepo.applyTemplateImport(rawJson, ImportConflictStrategy.SKIP_CONFLICTS)
        assertEquals(0, replay.importedTimeBlocksCount)
        assertEquals(0, replay.importedGoalsCount)
        assertEquals(0, replay.importedLifeDomainsCount)
        assertEquals(9, replay.skippedConflictsCount)
        assertEquals(1, database.p3GrowthDao().getAllLifeDomains().size)
        assertEquals(
            "Craft dependable software with steady focus",
            database.p3GrowthDao().getAllLifeDomains().single().mission,
        )
    }

    @Test
    fun templateImport_expandsRecurringTimeBlocksAndCompletesRecurringTask() = runTest {
        val rawJson = """
            {
              "format": "personal_os_template",
              "formatVersion": 1,
              "templateName": "Recurring Routine",
              "tasks": [
                {
                  "id": "tpl-rec-task",
                  "title": "Daily Journal Triage",
                  "priority": "MEDIUM",
                  "dueDayOffset": 0,
                  "recurrence": "DAILY"
                }
              ],
              "timeBlocks": [
                {
                  "id": "tpl-rec-tb",
                  "title": "Morning Focus",
                  "startTime": "08:00",
                  "endTime": "09:00",
                  "dayOffset": 0,
                  "recurrence": "DAILY",
                  "repeatCount": 3,
                  "taskId": "tpl-rec-task"
                }
              ]
            }
        """.trimIndent()

        val preview = templateRepo.previewTemplateImport(rawJson)
        assertEquals(3, preview.proposedTimeBlocksCount)
        assertEquals(1, preview.proposedTasksCount)

        val applied = templateRepo.applyTemplateImport(rawJson, ImportConflictStrategy.SKIP_CONFLICTS)
        assertEquals(3, applied.importedTimeBlocksCount)
        assertEquals(1, applied.importedTasksCount)

        val blocks = database.timeBlockDao().getAll()
        assertEquals(listOf("2026-11-17", "2026-11-18", "2026-11-19"), blocks.map { it.date })
        assertTrue(blocks.all { it.taskId == "tpl-rec-task" })
        assertEquals(3, blocks.map { it.id }.toSet().size)

        val taskRepo = TaskRepositoryImpl(database, database.taskDao(), database.timeBlockDao())
        taskRepo.updateStatus("tpl-rec-task", TaskStatus.COMPLETED, nowMillis = 100_000L)
        val allTasks = database.taskDao().getAll()
        assertEquals(2, allTasks.size)
        val nextTask = allTasks.first { it.id != "tpl-rec-task" }
        assertEquals("Daily Journal Triage", nextTask.title)
        assertEquals("2026-11-18", nextTask.deadlineDate)
        assertEquals(TaskStatus.NOT_STARTED.name, nextTask.status)
        assertEquals(RecurrencePattern.DAILY.name, nextTask.recurrencePattern)
    }

    private suspend fun seedSampleDatabase() {
        database.taskDao().upsert(
            TaskEntity(
                id = "task-1",
                title = "Original Task",
                description = null,
                status = "IN_PROGRESS",
                priority = "HIGH",
                deadlineDate = "2026-11-20",
                isArchived = false,
                archivedAt = null,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        database.timeBlockDao().upsert(
            TimeBlockEntity(
                id = "tb-1",
                title = "Deep Work",
                date = "2026-11-17",
                startAt = 10_000L,
                endAt = 20_000L,
                zoneId = "Asia/Makassar",
                status = "PLANNED",
                taskId = "task-1",
                habitId = null,
                note = null,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        database.habitDao().upsertHabit(
            HabitEntity(
                id = "hab-1",
                name = "Morning Run",
                description = null,
                trackingType = "BINARY",
                frequency = "DAILY",
                unit = null,
                isArchived = false,
                archivedAt = null,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        database.habitDao().insertTargetHistory(
            HabitTargetHistoryEntity(
                id = "th-1",
                habitId = "hab-1",
                targetValue = 1.0,
                frequency = "DAILY",
                unit = null,
                effectiveFrom = "2026-11-17",
                createdAt = 1_000L,
            ),
        )
        database.habitDao().insertLog(
            HabitLogEntity(
                id = "hl-1",
                habitId = "hab-1",
                targetHistoryId = "th-1",
                date = "2026-11-17",
                recordedValue = 1.0,
                isCompleted = true,
                note = null,
                createdAt = 1_500L,
                updatedAt = 1_500L,
            ),
        )
    }
}
