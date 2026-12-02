package com.personalos.domain.model.backup

import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.Task
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.SkillCompetency

const val BACKUP_FORMAT_ID = "personal_os_backup"
const val CURRENT_BACKUP_FORMAT_VERSION = 1
const val LEGACY_BACKUP_FORMAT_VERSION = 0

data class BackupPayload(
    val format: String = BACKUP_FORMAT_ID,
    val formatVersion: Int = CURRENT_BACKUP_FORMAT_VERSION,
    val exportedAt: Long,
    val appSchemaVersion: Int = 10,
    val timeBlocks: List<TimeBlock> = emptyList(),
    val timeBlockSeries: List<TimeBlockSeries> = emptyList(),
    val events: List<Event> = emptyList(),
    val actualActivities: List<ActualActivity> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitTargetHistories: List<HabitTargetHistory> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val lifeVisionStatement: String? = null,
    val lifeDomains: List<LifeDomain> = emptyList(),
    val personalValues: List<PersonalValue> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val milestones: List<Milestone> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val reflectionEntries: List<ReflectionEntry> = emptyList(),
    val learningItems: List<LearningItem> = emptyList(),
    val skillCompetencies: List<SkillCompetency> = emptyList(),
)

sealed interface BackupValidationResult {
    data class Valid(
        val payload: BackupPayload,
        val migratedFromVersion: Int? = null,
        val warnings: List<String> = emptyList(),
    ) : BackupValidationResult

    data class Invalid(
        val errors: List<String>,
    ) : BackupValidationResult
}

data class RestoreExecutionResult(
    val restoredCounts: Map<String, Int>,
    val safetyBackupJson: String,
    val warnings: List<String>,
)
