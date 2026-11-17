package com.personalos.ui.home

import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeEventRepository
import com.personalos.testing.FakeHabitRepository
import com.personalos.testing.FakeTaskRepository
import com.personalos.testing.FakeTimeBlockRepository
import com.personalos.testing.FakeTimeProvider
import com.personalos.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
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
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        activityRepo = FakeActualActivityRepository()
        timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        habitRepo = FakeHabitRepository()
        viewModel = HomeViewModel(
            timeBlockRepository = timeBlockRepo,
            eventRepository = FakeEventRepository(),
            actualActivityRepository = activityRepo,
            habitRepository = habitRepo,
            taskRepository = FakeTaskRepository(timeBlockRepo),
            completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepo),
            timeProvider = FakeTimeProvider(),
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
}
