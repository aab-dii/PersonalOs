package com.personalos.ui.growth

import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.testing.FakeActualActivityRepository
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
class GrowthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var habitRepo: FakeHabitRepository
    private lateinit var taskRepo: FakeTaskRepository
    private lateinit var viewModel: GrowthViewModel

    @Before
    fun setUp() {
        val activityRepo = FakeActualActivityRepository()
        val timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        habitRepo = FakeHabitRepository()
        taskRepo = FakeTaskRepository(timeBlockRepo)
        viewModel = GrowthViewModel(
            habitRepository = habitRepo,
            taskRepository = taskRepo,
            timeProvider = FakeTimeProvider(),
        )
    }

    @Test
    fun habitsAndTasks_createLogAndScheduleTimeBlocksCleanly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.createHabit(
            name = "Hydration",
            trackingType = HabitTrackingType.QUANTITY,
            frequency = HabitFrequency.DAILY,
            targetValue = 8.0,
            unit = "glasses",
        )
        assertEquals(1, viewModel.uiState.value.habits.size)
        val habitId = viewModel.uiState.value.habits.first().habit.id

        viewModel.recordHabitProgress(habitId, 8.0)
        assertTrue(viewModel.uiState.value.habits.first().todayLog?.isCompleted == true)

        viewModel.selectSection(GrowthSection.TASKS)
        assertEquals(GrowthSection.TASKS, viewModel.uiState.value.selectedSection)

        viewModel.createTask(title = "Prepare slides", priority = TaskPriority.HIGH)
        assertEquals(1, viewModel.uiState.value.tasks.size)
        val taskId = viewModel.uiState.value.tasks.first().task.id

        viewModel.scheduleTimeBlockForTask(
            taskId = taskId,
            blockTitle = "Slide outline",
            date = "2026-11-17",
            startAt = 10_000L,
            endAt = 20_000L,
        )
        assertEquals(1, viewModel.uiState.value.tasks.first().timeBlocks.size)

        viewModel.updateTaskStatus(taskId, TaskStatus.COMPLETED)
        assertEquals(TaskStatus.COMPLETED, viewModel.uiState.value.tasks.first().task.status)

        collector.cancel()
    }
}
