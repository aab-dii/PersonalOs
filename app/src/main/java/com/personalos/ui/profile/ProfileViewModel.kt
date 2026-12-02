package com.personalos.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.core.design.theme.ThemeMode
import com.personalos.data.demo.DemoDataSeeder
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TemplateImportRepository
import com.personalos.domain.repository.TimeBlockRepository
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

private data class LocalAccountProfileMeta(
    val displayName: String = ProfileViewModel.DEFAULT_DISPLAY_NAME,
    val bio: String = ProfileViewModel.DEFAULT_BIO,
    val email: String = "",
    val avatarInitialOverride: String? = null,
    val isSignedOut: Boolean = false,
)

data class ProfileUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val displayName: String = ProfileViewModel.DEFAULT_DISPLAY_NAME,
    val bio: String = ProfileViewModel.DEFAULT_BIO,
    val email: String = "",
    val avatarInitialOverride: String? = null,
    val isLocalSessionSignedOut: Boolean = false,
    val lifeVision: String = "",
    val lifeVisionUpdatedAt: Long? = null,
    val personalValues: List<PersonalValue> = emptyList(),
    val lifeDomains: List<LifeDomain> = emptyList(),
    val exportedBackupJson: String? = null,
    val pendingRestore: PendingRestore? = null,
    val pendingTemplateImport: PendingTemplateImport? = null,
    val statusMessage: String? = null,
    val infoMessage: String? = null,
    val errorMessage: String? = null,
) {
    val avatarInitial: String
        get() = avatarInitialOverride
            ?.trim()
            ?.take(2)
            ?.uppercase()
            ?.ifBlank { null }
            ?: displayName.trim().firstOrNull()?.uppercase()
            ?: "P"
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val appMetadataDao: AppMetadataDao,
    private val backupRestoreRepository: BackupRestoreRepository,
    private val templateImportRepository: TemplateImportRepository,
    private val p3GrowthRepository: P3GrowthRepository,
    private val timeBlockRepository: TimeBlockRepository,
    private val taskRepository: TaskRepository,
    private val timeProvider: TimeProvider,
    private val demoDataSeeder: DemoDataSeeder,
) : ViewModel() {

    init {
        viewModelScope.launch {
            runCatching { demoDataSeeder.seedIfEmptyOnLaunch() }
        }
    }

    private val exportedJsonFlow = MutableStateFlow<String?>(null)
    private val pendingRestoreFlow = MutableStateFlow<PendingRestore?>(null)
    private val pendingTemplateFlow = MutableStateFlow<PendingTemplateImport?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)
    private val infoFlow = MutableStateFlow<String?>(null)
    private val errorFlow = MutableStateFlow<String?>(null)

    private val themeModeFlow = appMetadataDao
        .observeByKey(KEY_THEME_MODE)
        .map { entity ->
            entity?.value?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM
        }

    private val localProfileFlow = combine(
        appMetadataDao.observeByKey(KEY_PROFILE_DISPLAY_NAME),
        appMetadataDao.observeByKey(KEY_PROFILE_BIO),
        appMetadataDao.observeByKey(KEY_PROFILE_EMAIL),
        appMetadataDao.observeByKey(KEY_PROFILE_AVATAR_INITIAL),
        appMetadataDao.observeByKey(KEY_PROFILE_SIGNED_OUT),
    ) { nameEntity, bioEntity, emailEntity, avatarEntity, signedOutEntity ->
        val signedOut = signedOutEntity?.value == "true"
        val resolvedName = when {
            nameEntity != null -> nameEntity.value.ifBlank { DEFAULT_DISPLAY_NAME }
            signedOut -> "Local User"
            else -> DEFAULT_DISPLAY_NAME
        }
        val resolvedBio = when {
            bioEntity != null -> bioEntity.value
            signedOut -> ""
            else -> DEFAULT_BIO
        }
        LocalAccountProfileMeta(
            displayName = resolvedName,
            bio = resolvedBio,
            email = emailEntity?.value.orEmpty(),
            avatarInitialOverride = avatarEntity?.value?.ifBlank { null },
            isSignedOut = signedOut,
        )
    }

    private val lifeVisionUpdatedAtFlow = appMetadataDao
        .observeByKey(P3GrowthRepository.KEY_LIFE_VISION_STATEMENT)
        .map { it?.updatedAt }

    private val lifeDirectionFlow = combine(
        p3GrowthRepository.observeLifeVision(),
        lifeVisionUpdatedAtFlow,
        p3GrowthRepository.observeActivePersonalValues(),
        p3GrowthRepository.observeActiveLifeDomains(),
    ) { vision, updatedAt, values, domains ->
        LifeDirectionSnapshot(
            vision = vision,
            visionUpdatedAt = updatedAt,
            values = values,
            domains = domains,
        )
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        themeModeFlow,
        localProfileFlow,
        lifeDirectionFlow,
        exportedJsonFlow,
        pendingRestoreFlow,
        pendingTemplateFlow,
        statusFlow,
        infoFlow,
        errorFlow,
    ) { values ->
        val account = values[1] as LocalAccountProfileMeta
        val direction = values[2] as LifeDirectionSnapshot
        ProfileUiState(
            themeMode = values[0] as ThemeMode,
            displayName = account.displayName,
            bio = account.bio,
            email = account.email,
            avatarInitialOverride = account.avatarInitialOverride,
            isLocalSessionSignedOut = account.isSignedOut,
            lifeVision = direction.vision,
            lifeVisionUpdatedAt = direction.visionUpdatedAt,
            personalValues = direction.values,
            lifeDomains = direction.domains,
            exportedBackupJson = values[3] as String?,
            pendingRestore = values[4] as PendingRestore?,
            pendingTemplateImport = values[5] as PendingTemplateImport?,
            statusMessage = values[6] as String?,
            infoMessage = values[7] as String?,
            errorMessage = values[8] as String?,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ProfileUiState(),
    )

    fun saveLocalProfile(
        displayName: String,
        bio: String,
        email: String,
    ) {
        val trimmedName = displayName.trim()
        if (trimmedName.isBlank()) {
            errorFlow.value = "Display name cannot be blank."
            statusFlow.value = null
            infoFlow.value = null
            return
        }
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                appMetadataDao.upsert(
                    AppMetadataEntity(
                        key = KEY_PROFILE_DISPLAY_NAME,
                        value = trimmedName,
                        updatedAt = now,
                    ),
                )
                appMetadataDao.upsert(
                    AppMetadataEntity(
                        key = KEY_PROFILE_BIO,
                        value = bio.trim(),
                        updatedAt = now,
                    ),
                )
                val trimmedEmail = email.trim()
                if (trimmedEmail.isBlank()) {
                    appMetadataDao.deleteByKey(KEY_PROFILE_EMAIL)
                } else {
                    appMetadataDao.upsert(
                        AppMetadataEntity(
                            key = KEY_PROFILE_EMAIL,
                            value = trimmedEmail,
                            updatedAt = now,
                        ),
                    )
                }
                appMetadataDao.upsert(
                    AppMetadataEntity(
                        key = KEY_PROFILE_SIGNED_OUT,
                        value = "false",
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Local profile saved."
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save local profile"
            }
        }
    }

    fun saveAvatarInitial(initial: String?) {
        viewModelScope.launch {
            runCatching {
                val cleaned = initial?.trim()?.take(2)?.uppercase().orEmpty()
                val now = timeProvider.nowMillis()
                if (cleaned.isBlank()) {
                    appMetadataDao.deleteByKey(KEY_PROFILE_AVATAR_INITIAL)
                } else {
                    appMetadataDao.upsert(
                        AppMetadataEntity(
                            key = KEY_PROFILE_AVATAR_INITIAL,
                            value = cleaned,
                            updatedAt = now,
                        ),
                    )
                }
                cleaned
            }.onSuccess { cleaned ->
                statusFlow.value = if (cleaned.isBlank()) {
                    "Avatar initial reset to display name."
                } else {
                    "Avatar initial updated to $cleaned."
                }
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update avatar initial"
            }
        }
    }

    fun signOutLocalSession() {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                // Only resets local identity preferences; all schedules, habits, goals, and notes stay intact.
                appMetadataDao.deleteByKey(KEY_PROFILE_DISPLAY_NAME)
                appMetadataDao.deleteByKey(KEY_PROFILE_BIO)
                appMetadataDao.deleteByKey(KEY_PROFILE_EMAIL)
                appMetadataDao.deleteByKey(KEY_PROFILE_AVATAR_INITIAL)
                appMetadataDao.upsert(
                    AppMetadataEntity(
                        key = KEY_PROFILE_SIGNED_OUT,
                        value = "true",
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Local session signed out. Workspace records remain stored on this device."
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to sign out local session"
            }
        }
    }

    fun showCloudSyncInfo() {
        statusFlow.value = null
        errorFlow.value = null
        infoFlow.value = "Cloud Sync is coming in a future update. Export a JSON copy in Backup & Restore anytime."
    }

    fun saveLifeVision(statement: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.saveLifeVision(statement, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Life Vision updated"
                infoFlow.value = null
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
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Value"
            }
        }
    }

    fun updatePersonalValue(
        value: PersonalValue,
        title: String,
        description: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertPersonalValue(
                    value.copy(
                        title = title.trim(),
                        description = description?.trim()?.ifBlank { null },
                        updatedAt = timeProvider.nowMillis(),
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Value updated"
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Value"
            }
        }
    }

    fun archivePersonalValue(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archivePersonalValue(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Value archived"
                infoFlow.value = null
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
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to seed Life Domains"
            }
        }
    }

    fun saveLifeDomain(
        name: String,
        mission: String? = null,
        description: String? = null,
        colorToken: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertLifeDomain(
                    LifeDomain(
                        id = IdGenerator.newId(),
                        name = name.trim(),
                        mission = mission?.trim()?.ifBlank { null },
                        description = description?.trim()?.ifBlank { null },
                        colorToken = colorToken?.trim()?.ifBlank { null },
                        sortOrder = uiState.value.lifeDomains.size,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Life Domain saved"
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save Life Domain"
            }
        }
    }

    fun renameLifeDomain(
        domain: LifeDomain,
        newName: String,
        newMission: String?,
        newDescription: String?,
        newColorToken: String? = domain.colorToken,
    ) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertLifeDomain(
                    domain.copy(
                        name = newName.trim(),
                        mission = newMission?.trim()?.ifBlank { null },
                        description = newDescription?.trim()?.ifBlank { null },
                        colorToken = newColorToken?.trim()?.ifBlank { null },
                        updatedAt = timeProvider.nowMillis(),
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Life Domain updated"
                infoFlow.value = null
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
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Life Domain"
            }
        }
    }

    fun scheduleTimeBlockSeriesForDomain(
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        note: String? = null,
        recurrence: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val (series, blocks) = TimeBlockSeriesHelper.buildSeriesAndInitialBlocks(
                    title = title,
                    baseDate = baseDate,
                    startHm = startHm,
                    endHm = endHm,
                    zoneId = timeProvider.currentZoneId(),
                    lifeDomainId = lifeDomainId,
                    note = note,
                    recurrence = recurrence,
                    recurrenceDays = recurrenceDays,
                    nowMillis = now,
                )
                if (series != null) {
                    timeBlockRepository.createRecurringSeries(series, blocks)
                } else {
                    timeBlockRepository.createSeries(blocks)
                }
            }.onSuccess {
                statusFlow.value = if (recurrence != RecurrencePattern.NONE) {
                    "Recurring TimeBlock series scheduled"
                } else {
                    "TimeBlock scheduled"
                }
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
            }
        }
    }

    fun scheduleTimeBlockForDomain(
        title: String,
        date: String,
        startAt: Long,
        endAt: Long,
        note: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                timeBlockRepository.upsert(
                    TimeBlock(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        date = date,
                        startAt = startAt,
                        endAt = endAt,
                        zoneId = timeProvider.currentZoneId(),
                        status = TimeBlockStatus.PLANNED,
                        lifeDomainId = lifeDomainId,
                        note = note?.trim()?.ifBlank { null },
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock scheduled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
            }
        }
    }

    fun createTaskForDomain(
        title: String,
        priority: TaskPriority,
        deadlineDate: String? = null,
        description: String? = null,
        recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val normalizedDeadline = deadlineDate?.trim()?.ifBlank { null }
                if (normalizedDeadline != null) {
                    DateTimeUtils.parseIsoDate(normalizedDeadline)
                }
                taskRepository.upsert(
                    Task(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        description = description?.trim()?.ifBlank { null },
                        status = TaskStatus.NOT_STARTED,
                        priority = priority,
                        deadlineDate = normalizedDeadline,
                        recurrencePattern = recurrencePattern,
                        recurrenceDays = RecurrencePattern.normalizeRecurrenceDays(recurrenceDays),
                        lifeDomainId = lifeDomainId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Task created"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to create Task"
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
                infoFlow.value = null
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
                infoFlow.value = null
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

    fun previewStarterTemplate(payload: TemplatePayload) {
        previewTemplateImport(templateImportRepository.encodeTemplateJson(payload))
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
                statusFlow.value = "Imported ${result.importedTimeBlocksCount} block(s), " +
                    "${result.importedTasksCount} task(s), ${result.importedHabitsCount} habit(s), " +
                    "${result.importedGoalsCount} goal(s) (${result.importedMilestonesCount} milestone(s)), " +
                    "and ${result.importedLifeDomainsCount} domain(s) (${result.skippedConflictsCount} skipped)."
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Template import failed"
            }
        }
    }

    fun cancelPendingTemplate() {
        pendingTemplateFlow.value = null
    }

    fun loadSampleDemoData() {
        viewModelScope.launch {
            runCatching {
                demoDataSeeder.seedSampleData()
            }.onSuccess {
                statusFlow.value = "Sample demo data loaded across all screens."
                infoFlow.value = null
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to load sample data"
            }
        }
    }

    fun clearMessages() {
        statusFlow.value = null
        infoFlow.value = null
        errorFlow.value = null
    }

    companion object {
        const val DEFAULT_DISPLAY_NAME = "Abdi"
        const val DEFAULT_BIO = "Intentional living, steady growth"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PROFILE_DISPLAY_NAME = "profile_display_name"
        private const val KEY_PROFILE_BIO = "profile_bio"
        private const val KEY_PROFILE_EMAIL = "profile_email"
        private const val KEY_PROFILE_AVATAR_INITIAL = "profile_avatar_initial"
        private const val KEY_PROFILE_SIGNED_OUT = "profile_local_signed_out"
    }
}

private data class LifeDirectionSnapshot(
    val vision: String,
    val visionUpdatedAt: Long?,
    val values: List<PersonalValue>,
    val domains: List<LifeDomain>,
)
