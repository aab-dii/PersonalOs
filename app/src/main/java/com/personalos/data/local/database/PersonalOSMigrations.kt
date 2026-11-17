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
}
