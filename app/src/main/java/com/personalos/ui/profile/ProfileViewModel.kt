package com.personalos.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.core.design.theme.ThemeMode
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.P3GrowthRepository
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
    val lifeVision: String = "",
    val personalValues: List<PersonalValue> = emptyList(),
    val lifeDomains: List<LifeDomain> = emptyList(),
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
    private val p3GrowthRepository: P3GrowthRepository,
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

    private val lifeDirectionFlow = combine(
        p3GrowthRepository.observeLifeVision(),
        p3GrowthRepository.observeActivePersonalValues(),
        p3GrowthRepository.observeActiveLifeDomains(),
    ) { vision, values, domains ->
        Triple(vision, values, domains)
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        themeModeFlow,
        lifeDirectionFlow,
        exportedJsonFlow,
        pendingRestoreFlow,
        pendingTemplateFlow,
        statusFlow,
        errorFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val direction = values[1] as Triple<String, List<PersonalValue>, List<LifeDomain>>
        ProfileUiState(
            themeMode = values[0] as ThemeMode,
            lifeVision = direction.first,
            personalValues = direction.second,
            lifeDomains = direction.third,
            exportedBackupJson = values[2] as String?,
            pendingRestore = values[3] as PendingRestore?,
            pendingTemplateImport = values[4] as PendingTemplateImport?,
            statusMessage = values[5] as String?,
            errorMessage = values[6] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProfileUiState(),
    )

    fun saveLifeVision(statement: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.saveLifeVision(statement, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Life Vision updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save Life Vision"
            }
        }
    }

    fun addPersonalValue(title: String, description: String? = null) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertPersonalValue(
                    PersonalValue(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        description = description?.trim()?.ifBlank { null },
                        sortOrder = uiState.value.personalValues.size,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Value added"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Value"
            }
        }
    }

    fun archivePersonalValue(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archivePersonalValue(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Value archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Value"
            }
        }
    }

    fun seedSuggestedLifeDomains() {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.seedSuggestedLifeDomains(timeProvider.nowMillis())
            }.onSuccess { added ->
                statusFlow.value = if (added > 0) {
                    "Added $added suggested Life Domain(s)."
                } else {
                    "All suggested Life Domains are already active."
                }
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to seed Life Domains"
            }
        }
    }

    fun saveLifeDomain(name: String, description: String? = null) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertLifeDomain(
                    LifeDomain(
                        id = IdGenerator.newId(),
                        name = name.trim(),
                        description = description?.trim()?.ifBlank { null },
                        sortOrder = uiState.value.lifeDomains.size,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Life Domain saved"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save Life Domain"
            }
        }
    }

    fun renameLifeDomain(domain: LifeDomain, newName: String, newDescription: String?) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertLifeDomain(
                    domain.copy(
                        name = newName.trim(),
                        description = newDescription?.trim()?.ifBlank { null },
                        updatedAt = timeProvider.nowMillis(),
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Life Domain updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Life Domain"
            }
        }
    }

    fun archiveLifeDomain(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveLifeDomain(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Life Domain archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Life Domain"
            }
        }
    }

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
                statusFlow.value = "Imported ${result.importedHabitsCount} habit(s), " +
                    "${result.importedTasksCount} task(s), and ${result.importedLifeDomainsCount} domain(s) " +
                    "(${result.skippedConflictsCount} skipped)."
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
