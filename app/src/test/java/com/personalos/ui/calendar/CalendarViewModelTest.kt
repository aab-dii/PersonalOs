package com.personalos.ui.calendar

import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeEventRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var activityRepo: FakeActualActivityRepository
    private lateinit var timeBlockRepo: FakeTimeBlockRepository
    private lateinit var eventRepo: FakeEventRepository
    private lateinit var taskRepo: FakeTaskRepository
    private lateinit var timeProvider: FakeTimeProvider
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        activityRepo = FakeActualActivityRepository()
        timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        eventRepo = FakeEventRepository()
        taskRepo = FakeTaskRepository(timeBlockRepo)
        timeProvider = FakeTimeProvider()
        viewModel = CalendarViewModel(
            timeBlockRepository = timeBlockRepo,
            eventRepository = eventRepo,
            actualActivityRepository = activityRepo,
            taskRepository = taskRepo,
            completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepo),
            timeProvider = timeProvider,
        )
    }

    @Test
    fun calendarWorkflows_createCompleteAndSwitchModesUpdateState() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals("2026-11-17", viewModel.uiState.value.selectedDate)
        assertEquals(CalendarViewMode.DAILY, viewModel.uiState.value.viewMode)

        viewModel.createTimeBlock(
            title = "Focus Block",
            startAt = 10_000L,
            endAt = 3_610_000L,
        )
        assertEquals(1, viewModel.uiState.value.timeBlocks.size)
        val createdBlock = viewModel.uiState.value.timeBlocks.first()

        viewModel.completeTimeBlock(createdBlock.id)
        assertEquals(TimeBlockStatus.COMPLETED, viewModel.uiState.value.timeBlocks.first().status)
        assertEquals(1, viewModel.uiState.value.actualActivities.size)

        viewModel.recordSpontaneousActivity("Walk", durationMinutes = 20L)
        assertEquals(2, viewModel.uiState.value.actualActivities.size)

        viewModel.setViewMode(CalendarViewMode.WEEKLY)
        assertEquals(CalendarViewMode.WEEKLY, viewModel.uiState.value.viewMode)
        assertEquals(7, viewModel.uiState.value.weekDates.size)

        // Validation error does not crash and surfaces readable message
        viewModel.createTimeBlock(title = "   ", startAt = 10_000L, endAt = 20_000L)
        assertNotNull(viewModel.uiState.value.errorMessage)
        viewModel.clearMessages()
        assertNull(viewModel.uiState.value.errorMessage)

        collector.cancel()
    }
}
