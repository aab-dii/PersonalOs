package com.personalos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.Task
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TimeBlockRepository
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

enum class CalendarViewMode {
    DAILY,
    WEEKLY,
}

data class CalendarUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "",
    val viewMode: CalendarViewMode = CalendarViewMode.DAILY,
    val weekDates: List<String> = emptyList(),
    val timeBlocks: List<TimeBlock> = emptyList(),
    val events: List<Event> = emptyList(),
    val actualActivities: List<ActualActivity> = emptyList(),
    val weekTimeBlocksByDate: Map<String, List<TimeBlock>> = emptyMap(),
    val weekEventsByDate: Map<String, List<Event>> = emptyMap(),
    val availableTasks: List<Task> = emptyList(),
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel @Inject constructor(
    private val timeBlockRepository: TimeBlockRepository,
    private val eventRepository: EventRepository,
    private val actualActivityRepository: ActualActivityRepository,
    private val taskRepository: TaskRepository,
    private val completeTimeBlockUseCase: CompleteTimeBlockUseCase,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val viewModeFlow = MutableStateFlow(CalendarViewMode.DAILY)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    private val rangeDataFlow = selectedDateFlow.flatMapLatest { date ->
        val weekDates = weekDatesContaining(date)
        val start = weekDates.first()
        val end = weekDates.last()
        combine(
            timeBlockRepository.observeByDateRange(start, end),
            eventRepository.observeByDateRange(start, end),
            actualActivityRepository.observeByDate(date),
            taskRepository.observeActiveTasks(),
        ) { weekBlocks, weekEvents, dayActivities, tasks ->
            RangeSnapshot(
                date = date,
                weekDates = weekDates,
                weekBlocks = weekBlocks,
                weekEvents = weekEvents,
                dayActivities = dayActivities,
                tasks = tasks,
            )
        }
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        rangeDataFlow,
        viewModeFlow,
        errorFlow,
        statusFlow,
    ) { snapshot, mode, error, status ->
        CalendarUiState(
            isLoading = false,
            selectedDate = snapshot.date,
            viewMode = mode,
            weekDates = snapshot.weekDates,
            timeBlocks = snapshot.weekBlocks.filter { it.date == snapshot.date },
            events = snapshot.weekEvents.filter { it.date == snapshot.date },
            actualActivities = snapshot.dayActivities,
            weekTimeBlocksByDate = snapshot.weekBlocks.groupBy { it.date },
            weekEventsByDate = snapshot.weekEvents.groupBy { it.date },
            availableTasks = snapshot.tasks,
            errorMessage = error,
            statusMessage = status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CalendarUiState(
            isLoading = true,
            selectedDate = selectedDateFlow.value,
            weekDates = weekDatesContaining(selectedDateFlow.value),
        ),
    )

    fun selectDate(isoDate: String) {
        selectedDateFlow.value = isoDate
    }

    fun shiftDate(days: Long) {
        val next = DateTimeUtils.parseIsoDate(selectedDateFlow.value).plusDays(days)
        selectedDateFlow.value = DateTimeUtils.toIsoDate(next)
    }

    fun setViewMode(mode: CalendarViewMode) {
        viewModeFlow.value = mode
    }

    fun createTimeBlock(
        title: String,
        startAt: Long,
        endAt: Long,
        date: String = selectedDateFlow.value,
        taskId: String? = null,
        note: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val block = TimeBlock(
                    id = IdGenerator.newId(),
                    title = title.trim(),
                    date = date,
                    startAt = startAt,
                    endAt = endAt,
                    zoneId = timeProvider.currentZoneId(),
                    status = TimeBlockStatus.PLANNED,
                    taskId = taskId,
                    note = note?.trim()?.ifBlank { null },
                    createdAt = now,
                    updatedAt = now,
                )
                timeBlockRepository.upsert(block)
            }.onSuccess {
                statusFlow.value = "TimeBlock scheduled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
            }
        }
    }

    fun completeTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                completeTimeBlockUseCase(timeBlockId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "TimeBlock completed and logged"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to complete TimeBlock"
            }
        }
    }

    fun skipTimeBlock(timeBlockId: String) {
        updateTimeBlockStatus(timeBlockId, TimeBlockStatus.SKIPPED, "TimeBlock skipped")
    }

    fun cancelTimeBlock(timeBlockId: String) {
        updateTimeBlockStatus(timeBlockId, TimeBlockStatus.CANCELLED, "TimeBlock cancelled")
    }

    fun rescheduleTimeBlock(
        timeBlockId: String,
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
    ) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.reschedule(
                    id = timeBlockId,
                    newDate = newDate,
                    newStartAt = newStartAt,
                    newEndAt = newEndAt,
                    newZoneId = timeProvider.currentZoneId(),
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock rescheduled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to reschedule TimeBlock"
            }
        }
    }

    fun createEvent(
        title: String,
        startAt: Long,
        endAt: Long,
        date: String = selectedDateFlow.value,
        location: String? = null,
        note: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val event = Event(
                    id = IdGenerator.newId(),
                    title = title.trim(),
                    date = date,
                    startAt = startAt,
                    endAt = endAt,
                    zoneId = timeProvider.currentZoneId(),
                    location = location?.trim()?.ifBlank { null },
                    note = note?.trim()?.ifBlank { null },
                    createdAt = now,
                    updatedAt = now,
                )
                eventRepository.upsert(event)
            }.onSuccess {
                statusFlow.value = "Event added"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Event"
            }
        }
    }

    fun cancelEvent(eventId: String) {
        viewModelScope.launch {
            runCatching {
                eventRepository.cancel(eventId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Event cancelled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to cancel Event"
            }
        }
    }

    fun recordSpontaneousActivity(
        name: String,
        durationMinutes: Long,
        category: String? = null,
        note: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                require(durationMinutes > 0L) { "Duration must be greater than 0 minutes" }
                val activity = ActualActivity.spontaneous(
                    name = name,
                    date = selectedDateFlow.value,
                    durationMillis = durationMinutes * 60_000L,
                    zoneId = timeProvider.currentZoneId(),
                    nowMillis = timeProvider.nowMillis(),
                    category = category,
                    note = note,
                )
                actualActivityRepository.upsert(activity)
            }.onSuccess {
                statusFlow.value = "Activity recorded"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to record Activity"
            }
        }
    }

    fun deleteActualActivity(activityId: String) {
        viewModelScope.launch {
            runCatching {
                actualActivityRepository.deleteById(activityId)
            }.onSuccess {
                statusFlow.value = "Activity removed"
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to remove Activity"
            }
        }
    }

    fun clearMessages() {
        errorFlow.value = null
        statusFlow.value = null
    }

    private fun updateTimeBlockStatus(
        timeBlockId: String,
        targetStatus: TimeBlockStatus,
        successMessage: String,
    ) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.updateStatus(
                    id = timeBlockId,
                    targetStatus = targetStatus,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = successMessage
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update TimeBlock"
            }
        }
    }

    private fun weekDatesContaining(isoDate: String): List<String> {
        val date = DateTimeUtils.parseIsoDate(isoDate)
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (0L..6L).map { offset -> DateTimeUtils.toIsoDate(monday.plusDays(offset)) }
    }

    private data class RangeSnapshot(
        val date: String,
        val weekDates: List<String>,
        val weekBlocks: List<TimeBlock>,
        val weekEvents: List<Event>,
        val dayActivities: List<ActualActivity>,
        val tasks: List<Task>,
    )
}
