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

    private companion object {
        const val TEST_DB = "personal_os_migration_test.db"
    }
}
