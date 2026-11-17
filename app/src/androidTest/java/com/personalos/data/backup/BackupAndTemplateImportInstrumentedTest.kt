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
import com.personalos.data.repository.TemplateImportRepositoryImpl
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.template.ImportConflictStrategy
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
