package com.personalos.ui.profile

import com.personalos.core.design.theme.ThemeMode
import com.personalos.data.demo.DemoDataSeeder
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.backup.BackupPayload
import com.personalos.domain.model.backup.BackupValidationResult
import com.personalos.domain.model.backup.RestoreExecutionResult
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportExecutionResult
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateValidationResult
import com.personalos.domain.repository.BackupRestoreRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TemplateImportRepository
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeEventRepository
import com.personalos.testing.FakeHabitRepository
import com.personalos.testing.FakeP3GrowthRepository
import com.personalos.testing.FakeTaskRepository
import com.personalos.testing.FakeTimeBlockRepository
import com.personalos.testing.FakeTimeProvider
import com.personalos.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var metadataDao: FakeAppMetadataDao
    private lateinit var p3Repo: FakeP3GrowthRepository
    private lateinit var timeProvider: FakeTimeProvider
    private lateinit var viewModel: ProfileViewModel

    @Before
    fun setUp() {
        metadataDao = FakeAppMetadataDao().apply {
            entries.value = mapOf(
                DemoDataSeeder.KEY_DEMO_SEEDED to AppMetadataEntity(
                    key = DemoDataSeeder.KEY_DEMO_SEEDED,
                    value = "true",
                    updatedAt = 1_794_900_000_000L,
                ),
            )
        }
        p3Repo = FakeP3GrowthRepository()
        timeProvider = FakeTimeProvider()
        val activityRepo = FakeActualActivityRepository()
        val timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        val taskRepo = FakeTaskRepository(timeBlockRepo)
        val demoSeeder = DemoDataSeeder(
            appMetadataDao = metadataDao,
            timeBlockRepository = timeBlockRepo,
            eventRepository = FakeEventRepository(),
            actualActivityRepository = activityRepo,
            habitRepository = FakeHabitRepository(),
            taskRepository = taskRepo,
            p3GrowthRepository = p3Repo,
            completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepo),
            timeProvider = timeProvider,
        )
        viewModel = ProfileViewModel(
            appMetadataDao = metadataDao,
            backupRestoreRepository = FakeBackupRestoreRepository(),
            templateImportRepository = FakeTemplateImportRepository(),
            p3GrowthRepository = p3Repo,
            timeBlockRepository = timeBlockRepo,
            taskRepository = taskRepo,
            timeProvider = timeProvider,
            demoDataSeeder = demoSeeder,
        )
    }

    @Test
    fun saveLocalProfile_persistsDisplayNameBioAndEmail_andUpdatesAvatarInitial() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals("Abdi", viewModel.uiState.value.displayName)
        assertEquals("A", viewModel.uiState.value.avatarInitial)

        viewModel.saveLocalProfile(
            displayName = "Zaidan",
            bio = "Calm deep work and outdoor walks",
            email = "zaidan@example.com",
        )

        val state = viewModel.uiState.value
        assertEquals("Zaidan", state.displayName)
        assertEquals("Z", state.avatarInitial)
        assertEquals("Calm deep work and outdoor walks", state.bio)
        assertEquals("zaidan@example.com", state.email)
        assertFalse(state.isLocalSessionSignedOut)
        assertEquals("Local profile saved.", state.statusMessage)

        viewModel.saveLocalProfile(
            displayName = "   ",
            bio = "Ignored",
            email = "",
        )
        assertEquals("Display name cannot be blank.", viewModel.uiState.value.errorMessage)

        collector.cancel()
    }

    @Test
    fun saveAvatarInitial_overridesDerivedInitial_andClearsWhenNull() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveAvatarInitial("po")
        assertEquals("PO", viewModel.uiState.value.avatarInitialOverride)
        assertEquals("PO", viewModel.uiState.value.avatarInitial)

        viewModel.saveAvatarInitial(null)
        assertNull(viewModel.uiState.value.avatarInitialOverride)
        assertEquals("A", viewModel.uiState.value.avatarInitial)

        collector.cancel()
    }

    @Test
    fun signOutLocalSession_resetsLocalProfileWithoutWipingDomainsOrVision() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveLifeVision("Keep building calmly")
        viewModel.saveLifeDomain(name = "Career & Professional", colorToken = "ocean")
        viewModel.saveLocalProfile("Abdi", "Focused maker", "abdi@local.dev")

        viewModel.signOutLocalSession()

        val state = viewModel.uiState.value
        assertTrue(state.isLocalSessionSignedOut)
        assertEquals("Local User", state.displayName)
        assertEquals("", state.bio)
        assertEquals("", state.email)
        assertEquals("Keep building calmly", state.lifeVision)
        assertEquals(1, state.lifeDomains.size)

        collector.cancel()
    }

    @Test
    fun saveAndUpdateLifeDomain_persistsSelectedColorTokenAndMission() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.saveLifeDomain(
            name = "Physical & Mental Wellbeing",
            mission = "Protect daily movement and restorative sleep",
            description = "Walks, stretching, and hydration",
            colorToken = "mint",
        )

        val created = viewModel.uiState.value.lifeDomains.single()
        assertEquals("mint", created.colorToken)
        assertEquals("Protect daily movement and restorative sleep", created.mission)

        viewModel.renameLifeDomain(
            domain = created,
            newName = "Wellbeing & Energy",
            newMission = "Sustain calm focus",
            newDescription = "Outdoor light and mobility",
            newColorToken = "peach",
        )

        val updated = viewModel.uiState.value.lifeDomains.single()
        assertEquals("Wellbeing & Energy", updated.name)
        assertEquals("peach", updated.colorToken)
        assertEquals("Sustain calm focus", updated.mission)
        assertEquals("Outdoor light and mobility", updated.description)

        collector.cancel()
    }

    @Test
    fun updatePersonalValue_andSetThemeMode_updateReactiveUiState() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.addPersonalValue("Clarity", "Choose meaningful work")
        val added = viewModel.uiState.value.personalValues.single()
        viewModel.updatePersonalValue(added, "Calm Clarity", "Protect morning focus blocks")

        val updated = viewModel.uiState.value.personalValues.single()
        assertEquals("Calm Clarity", updated.title)
        assertEquals("Protect morning focus blocks", updated.description)

        viewModel.setThemeMode(ThemeMode.NIGHT)
        assertEquals(ThemeMode.NIGHT, viewModel.uiState.value.themeMode)

        viewModel.showCloudSyncInfo()
        assertTrue(viewModel.uiState.value.infoMessage?.contains("Backup & Restore") == true)

        collector.cancel()
    }

    @Test
    fun lifeVisionUpdatedAt_reflectsPersistedMetadataTimestamp() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val expectedTimestamp = 1_795_100_000_000L
        metadataDao.upsert(
            AppMetadataEntity(
                key = P3GrowthRepository.KEY_LIFE_VISION_STATEMENT,
                value = "Calm intentional work",
                updatedAt = expectedTimestamp,
            ),
        )

        assertEquals(expectedTimestamp, viewModel.uiState.value.lifeVisionUpdatedAt)

        collector.cancel()
    }
}

private class FakeAppMetadataDao : AppMetadataDao {
    val entries = MutableStateFlow<Map<String, AppMetadataEntity>>(emptyMap())

    override suspend fun upsert(entry: AppMetadataEntity) {
        entries.value = entries.value + (entry.key to entry)
    }

    override suspend fun getByKey(key: String): AppMetadataEntity? = entries.value[key]

    override fun observeByKey(key: String): Flow<AppMetadataEntity?> =
        entries.map { map -> map[key] }

    override suspend fun deleteByKey(key: String) {
        entries.value = entries.value - key
    }
}

private class FakeBackupRestoreRepository : BackupRestoreRepository {
    override suspend fun exportBackupJson(): String = "{}"

    override fun validateBackupJson(rawJson: String): BackupValidationResult =
        BackupValidationResult.Valid(BackupPayload(exportedAt = 0L))

    override suspend fun restoreFromBackupJson(
        rawJson: String,
        confirmedDestructiveReplace: Boolean,
    ): RestoreExecutionResult = RestoreExecutionResult(
        restoredCounts = emptyMap(),
        safetyBackupJson = "{}",
        warnings = emptyList(),
    )
}

private class FakeTemplateImportRepository : TemplateImportRepository {
    override fun encodeTemplateJson(payload: TemplatePayload): String = "{}"

    override fun validateTemplateJson(rawJson: String): TemplateValidationResult =
        TemplateValidationResult.Valid(TemplatePayload(templateName = "Test"), emptyList())

    override suspend fun previewTemplateImport(rawJson: String): TemplateImportPreview =
        TemplateImportPreview(
            templateName = "Test",
            proposedHabitsCount = 0,
            proposedTasksCount = 0,
            conflicts = emptyList(),
            warnings = emptyList(),
            payload = TemplatePayload(templateName = "Test"),
        )

    override suspend fun applyTemplateImport(
        rawJson: String,
        strategy: ImportConflictStrategy,
    ): TemplateImportExecutionResult = TemplateImportExecutionResult(
        importedHabitsCount = 0,
        importedTasksCount = 0,
        skippedConflictsCount = 0,
        warnings = emptyList(),
    )
}
