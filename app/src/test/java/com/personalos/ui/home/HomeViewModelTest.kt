package com.personalos.ui.home

import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.growth.LifeDomain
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var activityRepo: FakeActualActivityRepository
    private lateinit var timeBlockRepo: FakeTimeBlockRepository
    private lateinit var habitRepo: FakeHabitRepository
    private lateinit var p3Repo: FakeP3GrowthRepository
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        activityRepo = FakeActualActivityRepository()
        timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        habitRepo = FakeHabitRepository()
        p3Repo = FakeP3GrowthRepository()
        viewModel = HomeViewModel(
            timeBlockRepository = timeBlockRepo,
            eventRepository = FakeEventRepository(),
            actualActivityRepository = activityRepo,
            habitRepository = habitRepo,
            taskRepository = FakeTaskRepository(timeBlockRepo),
            completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepo),
            timeProvider = FakeTimeProvider(),
            p3GrowthRepository = p3Repo,
            appMetadataDao = HomeFakeMetadataDao(),
        )
    }

    @Test
    fun homeOverview_updatesRecapOnQuickActionsAndCompletion() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        habitRepo.createHabitWithInitialTarget(
            Habit(
                id = "hab-1",
                name = "Stretch",
                trackingType = HabitTrackingType.BINARY,
                frequency = HabitFrequency.DAILY,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
            HabitTargetHistory(
                id = "th-1",
                habitId = "hab-1",
                targetValue = 1.0,
                frequency = HabitFrequency.DAILY,
                effectiveFrom = "2026-11-17",
                createdAt = 1_000L,
            ),
        )

        viewModel.quickCreateTimeBlock("Planning", startAt = 10_000L, endAt = 1_810_000L) // 30m
        val blockId = viewModel.uiState.value.upcomingBlocks.first().id
        viewModel.completeTimeBlock(blockId)
        viewModel.quickRecordActivity("Walk", durationMinutes = 15L)
        viewModel.quickToggleBinaryHabit("hab-1")
        viewModel.setRecapVisible(true)

        val state = viewModel.uiState.value
        assertTrue(state.isRecapSheetVisible)
        assertEquals(1, state.recap?.completedBlockCount)
        assertEquals(45L, state.recap?.actualMinutes)
        assertEquals(1, state.recap?.spontaneousActivityCount)
        assertEquals(1, state.recap?.completedHabitCount)

        collector.cancel()
    }

    @Test
    fun timeBlockNote_persistsFromCreateAndTaskScheduleToActualActivity() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.quickCreateTimeBlock(
            title = "Upper Body",
            startAt = 10_000L,
            endAt = 1_810_000L,
            note = "Push-up 4x12, Dumbbell Row 4x12",
        )
        val createdBlock = viewModel.uiState.value.upcomingBlocks.first { it.title == "Upper Body" }
        assertEquals("Push-up 4x12, Dumbbell Row 4x12", createdBlock.note)

        viewModel.completeTimeBlock(createdBlock.id)
        val loggedActivity = viewModel.uiState.value.recap?.actualActivities?.first { it.timeBlockId == createdBlock.id }
        assertEquals("Push-up 4x12, Dumbbell Row 4x12", loggedActivity?.note)

        viewModel.quickCreateTask(title = "Easy Run", priority = TaskPriority.HIGH)
        val taskId = viewModel.uiState.value.activeTasks.first { it.title == "Easy Run" }.id
        viewModel.scheduleTimeBlockForTask(
            taskId = taskId,
            blockTitle = "Easy Run Session",
            date = "2026-11-17",
            startAt = 2_000_000L,
            endAt = 3_800_000L,
            note = "Zone 2 pace 30m",
        )
        val taskBlock = viewModel.uiState.value.upcomingBlocks.first { it.taskId == taskId }
        assertEquals("Zone 2 pace 30m", taskBlock.note)

        collector.cancel()
    }

    @Test
    fun missionInheritance_inheritsFromTaskWhenUnspecified_andRespectsExplicitNone() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val domain = LifeDomain(
            id = "dom-wellbeing",
            name = "Physical & Mental Wellbeing",
            mission = "Build muscle and stamina",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        p3Repo.upsertLifeDomain(domain)

        viewModel.quickCreateTask(
            title = "Workout Plan",
            priority = TaskPriority.HIGH,
            lifeDomainId = domain.id,
        )
        val taskId = viewModel.uiState.value.activeTasks.first { it.title == "Workout Plan" }.id

        // 1. Unspecified (inheritLifeDomainIfUnspecified = true) inherits Task's Mission and propagates to ActualActivity
        viewModel.scheduleTimeBlockForTask(
            taskId = taskId,
            blockTitle = "Upper Body",
            date = "2026-11-17",
            startAt = 10_000L,
            endAt = 1_810_000L,
            note = "Push-up 4x12",
            lifeDomainId = null,
            inheritLifeDomainIfUnspecified = true,
        )
        val inheritedBlock = viewModel.uiState.value.upcomingBlocks.first { it.title == "Upper Body" }
        assertEquals(domain.id, inheritedBlock.lifeDomainId)

        viewModel.completeTimeBlock(inheritedBlock.id)
        val actualFromInherited = viewModel.uiState.value.recap?.actualActivities?.first { it.timeBlockId == inheritedBlock.id }
        assertEquals(domain.id, actualFromInherited?.lifeDomainId)

        // 2. Explicit None (inheritLifeDomainIfUnspecified = false, lifeDomainId = null) is NOT overwritten by Task's Mission
        viewModel.scheduleTimeBlockForTask(
            taskId = taskId,
            blockTitle = "Unlinked Session",
            date = "2026-11-17",
            startAt = 2_000_000L,
            endAt = 3_800_000L,
            lifeDomainId = null,
            inheritLifeDomainIfUnspecified = false,
        )
        val explicitNoneBlock = viewModel.uiState.value.upcomingBlocks.first { it.title == "Unlinked Session" }
        assertEquals(null, explicitNoneBlock.lifeDomainId)

        collector.cancel()
    }
}

private class HomeFakeMetadataDao : AppMetadataDao {
    private val map = MutableStateFlow<Map<String, AppMetadataEntity>>(emptyMap())

    override suspend fun upsert(entry: AppMetadataEntity) {
        map.value = map.value + (entry.key to entry)
    }

    override suspend fun getByKey(key: String): AppMetadataEntity? = map.value[key]

    override fun observeByKey(key: String): Flow<AppMetadataEntity?> = map.map { it[key] }

    override suspend fun deleteByKey(key: String) {
        map.value = map.value - key
    }
}
