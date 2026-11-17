package com.personalos.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Explicit Room schema migrations preserving local user records across versions.
 */
object PersonalOSMigrations {
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `time_blocks` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `start_at` INTEGER NOT NULL,
                    `end_at` INTEGER NOT NULL,
                    `zone_id` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `task_id` TEXT,
                    `habit_id` TEXT,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_date_start_at` ON `time_blocks` (`date`, `start_at`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_status` ON `time_blocks` (`status`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_task_id` ON `time_blocks` (`task_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_habit_id` ON `time_blocks` (`habit_id`)",
            )
        }
    }

    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `events` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `start_at` INTEGER NOT NULL,
                    `end_at` INTEGER NOT NULL,
                    `zone_id` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `location` TEXT,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_events_date_start_at` ON `events` (`date`, `start_at`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_events_status` ON `events` (`status`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `actual_activities` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `duration_millis` INTEGER NOT NULL,
                    `start_at` INTEGER,
                    `end_at` INTEGER,
                    `zone_id` TEXT NOT NULL,
                    `category` TEXT,
                    `note` TEXT,
                    `time_block_id` TEXT,
                    `task_id` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`time_block_id`) REFERENCES `time_blocks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_actual_activities_date_created_at` ON `actual_activities` (`date`, `created_at`)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_actual_activities_time_block_id` ON `actual_activities` (`time_block_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_actual_activities_task_id` ON `actual_activities` (`task_id`)",
            )
        }
    }
}
