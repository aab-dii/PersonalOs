package com.personalos.domain.repository

import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.backup.RestoreExecutionResult

interface BackupRestoreRepository {
    suspend fun exportBackupJson(): String

    fun validateBackupJson(rawJson: String): BackupValidationResult

    suspend fun restoreFromBackupJson(
        rawJson: String,
        confirmedDestructiveReplace: Boolean,
    ): RestoreExecutionResult
}
