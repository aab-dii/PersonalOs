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

    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `habits` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT,
                    `tracking_type` TEXT NOT NULL,
                    `frequency` TEXT NOT NULL,
                    `unit` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_habits_is_archived` ON `habits` (`is_archived`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `habit_target_history` (
                    `id` TEXT NOT NULL,
                    `habit_id` TEXT NOT NULL,
                    `target_value` REAL NOT NULL,
                    `frequency` TEXT NOT NULL,
                    `unit` TEXT,
                    `effective_from` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`habit_id`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_habit_target_history_habit_id_effective_from_created_at` " +
                    "ON `habit_target_history` (`habit_id`, `effective_from`, `created_at`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `habit_logs` (
                    `id` TEXT NOT NULL,
                    `habit_id` TEXT NOT NULL,
                    `target_history_id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `recorded_value` REAL NOT NULL,
                    `is_completed` INTEGER NOT NULL,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`habit_id`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`target_history_id`) REFERENCES `habit_target_history`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habit_id_date` ON `habit_logs` (`habit_id`, `date`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_habit_logs_date` ON `habit_logs` (`date`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_habit_logs_target_history_id` ON `habit_logs` (`target_history_id`)",
            )
        }
    }

    val MIGRATION_4_5: Migration = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tasks` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `description` TEXT,
                    `status` TEXT NOT NULL,
                    `priority` TEXT NOT NULL,
                    `deadline_date` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tasks_status_priority` ON `tasks` (`status`, `priority`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tasks_deadline_date` ON `tasks` (`deadline_date`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tasks_is_archived` ON `tasks` (`is_archived`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `time_blocks_new` (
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
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO `time_blocks_new` (
                    `id`, `title`, `date`, `start_at`, `end_at`, `zone_id`, `status`,
                    `task_id`, `habit_id`, `note`, `created_at`, `updated_at`
                )
                SELECT
                    `id`, `title`, `date`, `start_at`, `end_at`, `zone_id`, `status`,
                    CASE WHEN `task_id` IN (SELECT `id` FROM `tasks`) THEN `task_id` ELSE NULL END,
                    `habit_id`, `note`, `created_at`, `updated_at`
                FROM `time_blocks`
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `time_blocks`")
            db.execSQL("ALTER TABLE `time_blocks_new` RENAME TO `time_blocks`")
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

    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `life_domains` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `description` TEXT,
                    `color_token` TEXT,
                    `sort_order` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_life_domains_is_archived_sort_order` " +
                    "ON `life_domains` (`is_archived`, `sort_order`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `personal_values` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `description` TEXT,
                    `sort_order` INTEGER NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_personal_values_is_archived_sort_order` " +
                    "ON `personal_values` (`is_archived`, `sort_order`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `goals` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `description` TEXT,
                    `life_domain_id` TEXT,
                    `target_date` TEXT,
                    `status` TEXT NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_goals_life_domain_id` ON `goals` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_goals_is_archived_status` ON `goals` (`is_archived`, `status`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `milestones` (
                    `id` TEXT NOT NULL,
                    `goal_id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `target_date` TEXT,
                    `is_completed` INTEGER NOT NULL,
                    `completed_at` INTEGER,
                    `sort_order` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_milestones_goal_id_sort_order` " +
                    "ON `milestones` (`goal_id`, `sort_order`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `journal_entries` (
                    `id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `title` TEXT,
                    `content` TEXT NOT NULL,
                    `mood_tag` TEXT,
                    `life_domain_id` TEXT,
                    `goal_id` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_journal_entries_date_created_at` " +
                    "ON `journal_entries` (`date`, `created_at`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_journal_entries_life_domain_id` " +
                    "ON `journal_entries` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_journal_entries_goal_id` ON `journal_entries` (`goal_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `reflection_entries` (
                    `id` TEXT NOT NULL,
                    `date` TEXT NOT NULL,
                    `template_type` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `prompts_summary` TEXT NOT NULL,
                    `response_content` TEXT NOT NULL,
                    `life_domain_id` TEXT,
                    `goal_id` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reflection_entries_date_created_at` " +
                    "ON `reflection_entries` (`date`, `created_at`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reflection_entries_template_type` " +
                    "ON `reflection_entries` (`template_type`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reflection_entries_life_domain_id` " +
                    "ON `reflection_entries` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_reflection_entries_goal_id` " +
                    "ON `reflection_entries` (`goal_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `learning_items` (
                    `id` TEXT NOT NULL,
                    `topic` TEXT NOT NULL,
                    `resource_reference` TEXT,
                    `notes` TEXT,
                    `status` TEXT NOT NULL,
                    `progress_percent` INTEGER NOT NULL,
                    `life_domain_id` TEXT,
                    `goal_id` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_learning_items_is_archived_status` " +
                    "ON `learning_items` (`is_archived`, `status`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_learning_items_life_domain_id` " +
                    "ON `learning_items` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_learning_items_goal_id` " +
                    "ON `learning_items` (`goal_id`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `skill_competencies` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `level` TEXT NOT NULL,
                    `practice_notes` TEXT,
                    `life_domain_id` TEXT,
                    `goal_id` TEXT,
                    `is_archived` INTEGER NOT NULL,
                    `archived_at` INTEGER,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_skill_competencies_is_archived_name` " +
                    "ON `skill_competencies` (`is_archived`, `name`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_skill_competencies_life_domain_id` " +
                    "ON `skill_competencies` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_skill_competencies_goal_id` " +
                    "ON `skill_competencies` (`goal_id`)",
            )
        }
    }

    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `life_domains` ADD COLUMN `mission` TEXT")
        }
    }

    val MIGRATION_7_8: Migration = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `tasks` ADD COLUMN `recurrence_pattern` TEXT NOT NULL DEFAULT 'NONE'",
            )
        }
    }

    val MIGRATION_8_9: Migration = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE `tasks` ADD COLUMN `life_domain_id` TEXT REFERENCES `life_domains`(`id`) ON DELETE SET NULL",
            )
            db.execSQL(
                "ALTER TABLE `tasks` ADD COLUMN `recurrence_days` TEXT",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_tasks_life_domain_id` ON `tasks` (`life_domain_id`)",
            )

            db.execSQL(
                "ALTER TABLE `time_blocks` ADD COLUMN `life_domain_id` TEXT REFERENCES `life_domains`(`id`) ON DELETE SET NULL",
            )
            db.execSQL(
                "ALTER TABLE `time_blocks` ADD COLUMN `series_id` TEXT",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_life_domain_id` ON `time_blocks` (`life_domain_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_blocks_series_id` ON `time_blocks` (`series_id`)",
            )

            db.execSQL(
                "ALTER TABLE `actual_activities` ADD COLUMN `life_domain_id` TEXT REFERENCES `life_domains`(`id`) ON DELETE SET NULL",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_actual_activities_life_domain_id` ON `actual_activities` (`life_domain_id`)",
            )

            db.execSQL(
                "ALTER TABLE `habits` ADD COLUMN `life_domain_id` TEXT REFERENCES `life_domains`(`id`) ON DELETE SET NULL",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_habits_life_domain_id` ON `habits` (`life_domain_id`)",
            )
        }
    }

    val MIGRATION_9_10: Migration = object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `time_block_series` (" +
                    "`id` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`start_time` TEXT NOT NULL, " +
                    "`end_time` TEXT NOT NULL, " +
                    "`zone_id` TEXT NOT NULL, " +
                    "`recurrence_pattern` TEXT NOT NULL, " +
                    "`recurrence_days` TEXT, " +
                    "`anchor_date` TEXT NOT NULL, " +
                    "`end_date` TEXT, " +
                    "`is_active` INTEGER NOT NULL DEFAULT 1, " +
                    "`excluded_dates` TEXT, " +
                    "`task_id` TEXT, " +
                    "`life_domain_id` TEXT, " +
                    "`note` TEXT, " +
                    "`created_at` INTEGER NOT NULL, " +
                    "`updated_at` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`), " +
                    "FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL, " +
                    "FOREIGN KEY(`life_domain_id`) REFERENCES `life_domains`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL" +
                    ")",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_block_series_is_active` ON `time_block_series` (`is_active`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_block_series_task_id` ON `time_block_series` (`task_id`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_time_block_series_life_domain_id` ON `time_block_series` (`life_domain_id`)",
            )

            db.execSQL(
                "ALTER TABLE `time_blocks` ADD COLUMN `series_occurrence_date` TEXT",
            )
            db.execSQL(
                "UPDATE `time_blocks` SET `series_occurrence_date` = `date` " +
                    "WHERE `series_id` IS NOT NULL " +
                    "AND `id` IN (" +
                    "SELECT MIN(`id`) FROM `time_blocks` WHERE `series_id` IS NOT NULL GROUP BY `series_id`, `date`" +
                    ")",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_time_blocks_series_id_series_occurrence_date` " +
                    "ON `time_blocks` (`series_id`, `series_occurrence_date`)",
            )
        }
    }
}
