package com.personalos.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.TimeProvider
import com.personalos.core.design.theme.ThemeMode
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.TemplateImportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PendingRestore(
    val rawJson: String,
    val validation: BackupValidationResult.Valid,
)

data class PendingTemplateImport(
    val rawJson: String,
    val preview: TemplateImportPreview,
)

data class ProfileUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val exportedBackupJson: String? = null,
    val pendingRestore: PendingRestore? = null,
    val pendingTemplateImport: PendingTemplateImport? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val appMetadataDao: AppMetadataDao,
    private val backupRestoreRepository: BackupRestoreRepository,
    private val templateImportRepository: TemplateImportRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val exportedJsonFlow = MutableStateFlow<String?>(null)
    private val pendingRestoreFlow = MutableStateFlow<PendingRestore?>(null)
    private val pendingTemplateFlow = MutableStateFlow<PendingTemplateImport?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val themeModeFlow = appMetadataDao
        .observeByKey(KEY_THEME_MODE)
        .map { entity ->
            entity?.value?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM
        }

    val uiState: StateFlow<ProfileUiState> = combine(
        themeModeFlow,
        exportedJsonFlow,
        pendingRestoreFlow,
        pendingTemplateFlow,
        statusFlow,
        errorFlow,
    ) { values ->
        ProfileUiState(
            themeMode = values[0] as ThemeMode,
            exportedBackupJson = values[1] as String?,
            pendingRestore = values[2] as PendingRestore?,
            pendingTemplateImport = values[3] as PendingTemplateImport?,
            statusMessage = values[4] as String?,
            errorMessage = values[5] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProfileUiState(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            appMetadataDao.upsert(
                AppMetadataEntity(
                    key = KEY_THEME_MODE,
                    value = mode.name,
                    updatedAt = timeProvider.nowMillis(),
                ),
            )
        }
    }

    fun exportBackup(onReady: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            runCatching {
                backupRestoreRepository.exportBackupJson()
            }.onSuccess { json ->
                exportedJsonFlow.value = json
                statusFlow.value = "Backup JSON generated (${json.length} chars)"
                errorFlow.value = null
                onReady?.invoke(json)
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Failed to export backup"
            }
        }
    }

    fun dismissExportedBackup() {
        exportedJsonFlow.value = null
    }

    fun validateBackupForRestore(rawJson: String) {
        when (val result = backupRestoreRepository.validateBackupJson(rawJson)) {
            is BackupValidationResult.Valid -> {
                pendingRestoreFlow.value = PendingRestore(rawJson, result)
                errorFlow.value = null
            }
            is BackupValidationResult.Invalid -> {
                pendingRestoreFlow.value = null
                errorFlow.value = result.errors.joinToString("\n")
            }
        }
    }

    fun confirmRestore() {
        val pending = pendingRestoreFlow.value ?: return
        viewModelScope.launch {
            runCatching {
                backupRestoreRepository.restoreFromBackupJson(
                    rawJson = pending.rawJson,
                    confirmedDestructiveReplace = true,
                )
            }.onSuccess { result ->
                pendingRestoreFlow.value = null
                val total = result.restoredCounts.values.sum()
                statusFlow.value = "Restored $total records safely (pre-restore safety copy saved)."
                errorFlow.value = null
            }.onFailure { err ->
                pendingRestoreFlow.value = null
                errorFlow.value = err.message ?: "Restore failed; existing data preserved."
            }
        }
    }

    fun cancelPendingRestore() {
        pendingRestoreFlow.value = null
    }

    fun previewTemplateImport(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                templateImportRepository.previewTemplateImport(rawJson)
            }.onSuccess { preview ->
                pendingTemplateFlow.value = PendingTemplateImport(rawJson, preview)
                errorFlow.value = null
            }.onFailure { err ->
                pendingTemplateFlow.value = null
                errorFlow.value = err.message ?: "Invalid template file"
            }
        }
    }

    fun applyPendingTemplate(strategy: ImportConflictStrategy) {
        val pending = pendingTemplateFlow.value ?: return
        viewModelScope.launch {
            runCatching {
                templateImportRepository.applyTemplateImport(pending.rawJson, strategy)
            }.onSuccess { result ->
                pendingTemplateFlow.value = null
                statusFlow.value = "Imported ${result.importedHabitsCount} habit(s) and " +
                    "${result.importedTasksCount} task(s) (${result.skippedConflictsCount} skipped)."
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Template import failed"
            }
        }
    }

    fun cancelPendingTemplate() {
        pendingTemplateFlow.value = null
    }

    fun clearMessages() {
        statusFlow.value = null
        errorFlow.value = null
    }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
    }
}
