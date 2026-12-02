package com.personalos.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalOSMigrationTest {
    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PersonalOSDatabase::class.java,
    )

    @Test
    fun createDatabaseVersion1_succeedsWithExportedSchema() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO app_metadata (`key`, value, updated_at)
                VALUES ('bootstrap', 'ready', 1794940200000)
                """.trimIndent(),
            )
            db.query("SELECT `key`, value, updated_at FROM app_metadata").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("bootstrap", cursor.getString(0))
                assertEquals("ready", cursor.getString(1))
                assertEquals(1794940200000L, cursor.getLong(2))
            }
        }
    }

    @Test
    fun migrate1To2_preservesAppMetadataAndCreatesTimeBlocksTable() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO app_metadata (`key`, value, updated_at)
                VALUES ('bootstrap', 'v1_data', 1794940200000)
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            2,
            true,
            PersonalOSMigrations.MIGRATION_1_2,
        ).use { db ->
            db.query("SELECT `key`, value FROM app_metadata").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("bootstrap", cursor.getString(0))
                assertEquals("v1_data", cursor.getString(1))
            }

            db.execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, note, created_at, updated_at
                ) VALUES (
                    'tb-1', 'Deep Work', '2026-11-17', 1000, 2000, 'Asia/Makassar', 'PLANNED',
                    NULL, NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )

            db.query("SELECT id, title, status FROM time_blocks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("tb-1", cursor.getString(0))
                assertEquals("Deep Work", cursor.getString(1))
                assertEquals("PLANNED", cursor.getString(2))
            }
        }
    }

    @Test
    fun migrate2To3_preservesTimeBlocksAndCreatesEventsAndActualActivitiesTables() {
        helper.createDatabase(TEST_DB, 2).use { db ->
            db.execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, note, created_at, updated_at
                ) VALUES (
                    'tb-v2', 'Carry Over Block', '2026-11-17', 1000, 3700000, 'Asia/Makassar', 'PLANNED',
                    NULL, NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            3,
            true,
            PersonalOSMigrations.MIGRATION_2_3,
        ).use { db ->
            db.query("SELECT id, title FROM time_blocks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("tb-v2", cursor.getString(0))
                assertEquals("Carry Over Block", cursor.getString(1))
            }

            db.execSQL(
                """
                INSERT INTO events (
                    id, title, date, start_at, end_at, zone_id, status,
                    location, note, created_at, updated_at
                ) VALUES (
                    'ev-1', 'Standup', '2026-11-17', 1000, 2000, 'Asia/Makassar', 'SCHEDULED',
                    NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO actual_activities (
                    id, name, date, duration_millis, start_at, end_at, zone_id,
                    category, note, time_block_id, task_id, created_at, updated_at
                ) VALUES (
                    'act-1', 'Carry Over Block', '2026-11-17', 3699000, 1000, 3700000, 'Asia/Makassar',
                    NULL, NULL, 'tb-v2', NULL, 4000, 4000
                )
                """.trimIndent(),
            )
            db.query("SELECT id, time_block_id FROM actual_activities").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("act-1", cursor.getString(0))
                assertEquals("tb-v2", cursor.getString(1))
            }
        }
    }

    @Test
    fun migrate3To4_preservesPriorTablesAndCreatesHabitTables() {
        helper.createDatabase(TEST_DB, 3).use { db ->
            db.execSQL(
                """
                INSERT INTO events (
                    id, title, date, start_at, end_at, zone_id, status,
                    location, note, created_at, updated_at
                ) VALUES (
                    'ev-v3', 'Carry Event', '2026-11-17', 1000, 2000, 'Asia/Makassar', 'SCHEDULED',
                    NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            4,
            true,
            PersonalOSMigrations.MIGRATION_3_4,
        ).use { db ->
            db.query("SELECT id, title FROM events").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("ev-v3", cursor.getString(0))
                assertEquals("Carry Event", cursor.getString(1))
            }

            db.execSQL(
                """
                INSERT INTO habits (
                    id, name, description, tracking_type, frequency, unit,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'hab-1', 'Walk', NULL, 'DURATION', 'DAILY', 'min',
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO habit_target_history (
                    id, habit_id, target_value, frequency, unit, effective_from, created_at
                ) VALUES (
                    'th-1', 'hab-1', 30.0, 'DAILY', 'min', '2026-11-17', 1000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO habit_logs (
                    id, habit_id, target_history_id, date, recorded_value, is_completed,
                    note, created_at, updated_at
                ) VALUES (
                    'hl-1', 'hab-1', 'th-1', '2026-11-17', 30.0, 1, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
        }
    }

    @Test
    fun migrate4To5_preservesPriorTablesAndLinksTimeBlocksForeignKey() {
        helper.createDatabase(TEST_DB, 4).use { db ->
            db.execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, note, created_at, updated_at
                ) VALUES (
                    'tb-v4', 'Orphaned Task Ref', '2026-11-17', 1000, 2000, 'Asia/Makassar', 'PLANNED',
                    'missing-task', NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            5,
            true,
            PersonalOSMigrations.MIGRATION_4_5,
        ).use { db ->
            // Dangling task_id was safely set to NULL while preserving the TimeBlock
            db.query("SELECT id, task_id FROM time_blocks WHERE id = 'tb-v4'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("tb-v4", cursor.getString(0))
                assertTrue(cursor.isNull(1))
            }

            db.execSQL(
                """
                INSERT INTO tasks (
                    id, title, description, status, priority, deadline_date,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'task-v5', 'Ship P1', NULL, 'IN_PROGRESS', 'HIGH', '2026-11-20',
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            db.query("SELECT id, title, priority FROM tasks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("task-v5", cursor.getString(0))
                assertEquals("Ship P1", cursor.getString(1))
                assertEquals("HIGH", cursor.getString(2))
            }
        }
    }

    @Test
    fun migrate5To6_preservesPriorTablesAndCreatesP3GrowthTables() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                """
                INSERT INTO tasks (
                    id, title, description, status, priority, deadline_date,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'task-v5-keep', 'Existing Task', NULL, 'NOT_STARTED', 'MEDIUM', NULL,
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            6,
            true,
            PersonalOSMigrations.MIGRATION_5_6,
        ).use { db ->
            db.query("SELECT id, title FROM tasks WHERE id = 'task-v5-keep'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Existing Task", cursor.getString(1))
            }

            db.execSQL(
                """
                INSERT INTO life_domains (
                    id, name, description, color_token, sort_order,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'dom-1', 'Wellbeing', NULL, NULL, 0, 0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO goals (
                    id, title, description, life_domain_id, target_date, status,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'goal-1', 'Consistent Sleep', NULL, 'dom-1', '2026-12-31', 'ACTIVE',
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            db.query("SELECT id, title, life_domain_id FROM goals WHERE id = 'goal-1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Consistent Sleep", cursor.getString(1))
                assertEquals("dom-1", cursor.getString(2))
            }
        }
    }

    @Test
    fun migrate6To7_preservesExistingLifeDomainsAndAddsMissionColumn() {
        helper.createDatabase(TEST_DB, 6).apply {
            execSQL(
                """
                INSERT INTO life_domains (
                    id, name, description, color_token, sort_order,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'dom-v6', 'Career & Professional', 'Work and craft scope', NULL, 0,
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            7,
            true,
            PersonalOSMigrations.MIGRATION_6_7,
        ).use { db ->
            db.query(
                "SELECT id, name, mission, description FROM life_domains WHERE id = 'dom-v6'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Career & Professional", cursor.getString(1))
                assertTrue(cursor.isNull(2))
                assertEquals("Work and craft scope", cursor.getString(3))
            }

            db.execSQL(
                "UPDATE life_domains SET mission = 'Long-term craft mastery' WHERE id = 'dom-v6'",
            )
            db.query(
                "SELECT mission, description FROM life_domains WHERE id = 'dom-v6'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Long-term craft mastery", cursor.getString(0))
                assertEquals("Work and craft scope", cursor.getString(1))
            }
        }
    }

    @Test
    fun migrate7To8_preservesExistingTasksAndAddsRecurrenceColumn() {
        helper.createDatabase(TEST_DB, 7).apply {
            execSQL(
                """
                INSERT INTO tasks (
                    id, title, description, status, priority, deadline_date,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'task-v7', 'Existing Task', NULL, 'NOT_STARTED', 'MEDIUM', '2026-11-20',
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            8,
            true,
            PersonalOSMigrations.MIGRATION_7_8,
        ).use { db ->
            db.query(
                "SELECT id, title, recurrence_pattern FROM tasks WHERE id = 'task-v7'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Existing Task", cursor.getString(1))
                assertEquals("NONE", cursor.getString(2))
            }
        }
    }

    @Test
    fun migrate8To9_preservesExistingDataRegistersForeignKeysAndSetsNullOnDomainDelete() {
        helper.createDatabase(TEST_DB, 8).apply {
            execSQL(
                """
                INSERT INTO life_domains (
                    id, name, mission, description, color_token, sort_order,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'dom-v8', 'Wellbeing', 'Build muscle & stamina', NULL, 'mint', 0,
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO tasks (
                    id, title, description, status, priority, deadline_date,
                    recurrence_pattern, is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'task-v8', 'Legacy Task', NULL, 'NOT_STARTED', 'MEDIUM', NULL,
                    'NONE', 0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, note, created_at, updated_at
                ) VALUES (
                    'tb-v8', 'Legacy Block', '2026-11-22', 1000, 2000, 'Asia/Makassar', 'PLANNED',
                    'task-v8', NULL, 'Keep note', 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO actual_activities (
                    id, name, date, duration_millis, start_at, end_at, zone_id,
                    category, note, time_block_id, task_id, created_at, updated_at
                ) VALUES (
                    'act-v8', 'Legacy Run', '2026-11-22', 60000, 1000, 61000, 'Asia/Makassar',
                    NULL, NULL, NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            execSQL(
                """
                INSERT INTO habits (
                    id, name, description, tracking_type, frequency, unit,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'hab-v8', 'Legacy Habit', NULL, 'BINARY', 'DAILY', NULL,
                    0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            9,
            true,
            PersonalOSMigrations.MIGRATION_8_9,
        ).use { db ->
            db.execSQL("PRAGMA foreign_keys = ON")

            // Existing rows preserved with NULL life_domain_id
            db.query("SELECT title, life_domain_id FROM tasks WHERE id = 'task-v8'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Legacy Task", c.getString(0))
                assertTrue(c.isNull(1))
            }

            // Verify Foreign Keys are registered in SQLite PRAGMA foreign_key_list
            listOf("tasks", "time_blocks", "actual_activities", "habits").forEach { table ->
                var foundDomainFk = false
                db.query("PRAGMA foreign_key_list(`$table`)").use { c ->
                    while (c.moveToNext()) {
                        val refTable = c.getString(c.getColumnIndexOrThrow("table"))
                        val fromCol = c.getString(c.getColumnIndexOrThrow("from"))
                        val onDelete = c.getString(c.getColumnIndexOrThrow("on_delete"))
                        if (refTable == "life_domains" && fromCol == "life_domain_id" && onDelete == "SET NULL") {
                            foundDomainFk = true
                        }
                    }
                }
                assertTrue("Expected ON DELETE SET NULL FK on $table.life_domain_id", foundDomainFk)
            }

            // Verify indexes exist
            val expectedIndexes = mapOf(
                "tasks" to "index_tasks_life_domain_id",
                "time_blocks" to "index_time_blocks_life_domain_id",
                "actual_activities" to "index_actual_activities_life_domain_id",
                "habits" to "index_habits_life_domain_id",
            )
            expectedIndexes.forEach { (table, indexName) ->
                var foundIndex = false
                db.query("PRAGMA index_list(`$table`)").use { c ->
                    while (c.moveToNext()) {
                        if (c.getString(c.getColumnIndexOrThrow("name")) == indexName) {
                            foundIndex = true
                        }
                    }
                }
                assertTrue("Expected index $indexName on $table", foundIndex)
            }

            // Test ON DELETE SET NULL behavior with PRAGMA foreign_keys = ON
            db.execSQL("UPDATE tasks SET life_domain_id = 'dom-v8' WHERE id = 'task-v8'")
            db.execSQL("UPDATE time_blocks SET life_domain_id = 'dom-v8' WHERE id = 'tb-v8'")
            db.execSQL("UPDATE actual_activities SET life_domain_id = 'dom-v8' WHERE id = 'act-v8'")
            db.execSQL("UPDATE habits SET life_domain_id = 'dom-v8' WHERE id = 'hab-v8'")

            db.execSQL("DELETE FROM life_domains WHERE id = 'dom-v8'")

            listOf(
                "SELECT life_domain_id FROM tasks WHERE id = 'task-v8'",
                "SELECT life_domain_id FROM time_blocks WHERE id = 'tb-v8'",
                "SELECT life_domain_id FROM actual_activities WHERE id = 'act-v8'",
                "SELECT life_domain_id FROM habits WHERE id = 'hab-v8'",
            ).forEach { query ->
                db.query(query).use { c ->
                    assertTrue(c.moveToFirst())
                    assertTrue("Expected NULL after ON DELETE SET NULL for: $query", c.isNull(0))
                }
            }
        }
    }

    @Test
    fun migrate9To10_createsSeriesTableBackfillsDeduplicatedOccurrenceDatesAndPreservesLegacySeries() {
        helper.createDatabase(TEST_DB, 9).use { db ->
            db.execSQL(
                """
                INSERT INTO life_domains (
                    id, name, mission, description, color_token, sort_order,
                    is_archived, archived_at, created_at, updated_at
                ) VALUES (
                    'dom-v9', 'Health', NULL, NULL, NULL, 0, 0, NULL, 1000, 1000
                )
                """.trimIndent(),
            )
            // Two duplicate legacy rows sharing (series_id, date) + one standalone block
            db.execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, life_domain_id, series_id, note, created_at, updated_at
                ) VALUES
                ('tb-v9-1', 'Legacy Series', '2026-11-17', 1000, 2000, 'UTC', 'PLANNED', NULL, NULL, 'dom-v9', 'legacy-series', NULL, 1000, 1000),
                ('tb-v9-2', 'Legacy Series Dup', '2026-11-17', 3000, 4000, 'UTC', 'COMPLETED', NULL, NULL, 'dom-v9', 'legacy-series', NULL, 1000, 1000),
                ('tb-v9-standalone', 'Standalone', '2026-11-18', 5000, 6000, 'UTC', 'PLANNED', NULL, NULL, NULL, NULL, NULL, 1000, 1000)
                """.trimIndent(),
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            10,
            true,
            PersonalOSMigrations.MIGRATION_9_10,
        ).use { db ->
            db.execSQL("PRAGMA foreign_keys = ON")

            // Verify MIN(id) got series_occurrence_date backfilled while duplicate survived safely
            db.query("SELECT series_occurrence_date FROM time_blocks WHERE id = 'tb-v9-1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("2026-11-17", c.getString(0))
            }
            db.query("SELECT series_occurrence_date FROM time_blocks WHERE id = 'tb-v9-2'").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
            }

            // Legacy v9 series must NOT have invented time_block_series metadata
            db.query("SELECT COUNT(*) FROM time_block_series").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(0, c.getInt(0))
            }

            // Standalone blocks with NULL series_id & NULL series_occurrence_date can insert multiple rows
            db.execSQL(
                """
                INSERT INTO time_blocks (
                    id, title, date, start_at, end_at, zone_id, status,
                    task_id, habit_id, life_domain_id, series_id, series_occurrence_date, note, created_at, updated_at
                ) VALUES (
                    'tb-standalone-2', 'Standalone 2', '2026-11-19', 7000, 8000, 'UTC', 'PLANNED',
                    NULL, NULL, NULL, NULL, NULL, NULL, 1000, 1000
                )
                """.trimIndent(),
            )

            // Unique index prevents duplicate non-null (series_id, series_occurrence_date)
            var uniqueViolation = false
            try {
                db.execSQL(
                    """
                    INSERT INTO time_blocks (
                        id, title, date, start_at, end_at, zone_id, status,
                        task_id, habit_id, life_domain_id, series_id, series_occurrence_date, note, created_at, updated_at
                    ) VALUES (
                        'tb-dup-slot', 'Dup Slot', '2026-11-17', 9000, 10000, 'UTC', 'PLANNED',
                        NULL, NULL, NULL, 'legacy-series', '2026-11-17', NULL, 1000, 1000
                    )
                    """.trimIndent(),
                )
            } catch (_: android.database.sqlite.SQLiteConstraintException) {
                uniqueViolation = true
            }
            assertTrue("Expected unique index to reject duplicate (series_id, series_occurrence_date)", uniqueViolation)
        }
    }

    private companion object {
        const val TEST_DB = "personal_os_migration_test.db"
    }
}
