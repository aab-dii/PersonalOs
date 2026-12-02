package com.personalos.ui.calendar

import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeEventRepository
import com.personalos.testing.FakeP3GrowthRepository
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
            p3GrowthRepository = FakeP3GrowthRepository(),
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

    @Test
    fun calendarDetailAndFilters_updateEditDeleteAndWeeklyMinutesCleanly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Daily filter switching
        viewModel.setDailyFilter(CalendarDailyFilter.TIME_BLOCKS)
        assertEquals(CalendarDailyFilter.TIME_BLOCKS, viewModel.uiState.value.dailyFilter)

        // Create, edit, and delete TimeBlock
        viewModel.createTimeBlock(
            title = "Draft Block",
            startAt = 10_000L,
            endAt = 1_810_000L,
        )
        val block = viewModel.uiState.value.timeBlocks.first()
        viewModel.updateTimeBlock(block.copy(title = "Updated Focus Block"))
        assertEquals("Updated Focus Block", viewModel.uiState.value.timeBlocks.first().title)

        // Create and edit Event
        viewModel.createEvent(
            title = "Team Sync",
            startAt = 2_000_000L,
            endAt = 5_600_000L,
            location = "Desk",
        )
        val ev = viewModel.uiState.value.events.first()
        viewModel.updateEvent(ev.copy(title = "Architecture Sync", location = "Room B"))
        assertEquals("Architecture Sync", viewModel.uiState.value.events.first().title)
        assertEquals("Room B", viewModel.uiState.value.events.first().location)

        // Spontaneous activity + edit + weekly minutes summary
        viewModel.recordSpontaneousActivity("Reading", durationMinutes = 25L)
        val activity = viewModel.uiState.value.actualActivities.first()
        viewModel.updateActualActivity(activity.copy(name = "Deep Reading", durationMillis = 35L * 60_000L))
        assertEquals("Deep Reading", viewModel.uiState.value.actualActivities.first().name)
        assertEquals(35L, viewModel.uiState.value.weekActualMinutesByDate["2026-11-17"])

        // Delete planned TimeBlock
        viewModel.deleteTimeBlock(block.id)
        assertEquals(0, viewModel.uiState.value.timeBlocks.size)

        collector.cancel()
    }
}
