package com.personalos.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.P3GrowthRepository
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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

enum class CalendarViewMode {
    DAILY,
    WEEKLY,
}

enum class CalendarDailyFilter {
    ALL,
    TIME_BLOCKS,
    EVENTS,
    ACTUAL,
}

data class CalendarUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "",
    val viewMode: CalendarViewMode = CalendarViewMode.DAILY,
    val dailyFilter: CalendarDailyFilter = CalendarDailyFilter.ALL,
    val weekDates: List<String> = emptyList(),
    val timeBlocks: List<TimeBlock> = emptyList(),
    val events: List<Event> = emptyList(),
    val actualActivities: List<ActualActivity> = emptyList(),
    val weekTimeBlocksByDate: Map<String, List<TimeBlock>> = emptyMap(),
    val weekEventsByDate: Map<String, List<Event>> = emptyMap(),
    val weekActualMinutesByDate: Map<String, Long> = emptyMap(),
    val availableTasks: List<Task> = emptyList(),
    val lifeDomains: List<LifeDomain> = emptyList(),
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
    private val p3GrowthRepository: P3GrowthRepository,
    private val completeTimeBlockUseCase: CompleteTimeBlockUseCase,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val viewModeFlow = MutableStateFlow(CalendarViewMode.DAILY)
    private val dailyFilterFlow = MutableStateFlow(CalendarDailyFilter.ALL)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    init {
        selectedDateFlow
            .onEach { date ->
                val weekEnd = weekDatesContaining(date).last()
                runCatching {
                    timeBlockRepository.ensureRollingSeriesGenerated(
                        todayIso = timeProvider.todayIsoDate(),
                        requestedRangeEndIso = weekEnd,
                        nowMillis = timeProvider.nowMillis(),
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    private val rangeDataFlow = selectedDateFlow.flatMapLatest { date ->
        val weekDates = weekDatesContaining(date)
        val start = weekDates.first()
        val end = weekDates.last()
        combine(
            timeBlockRepository.observeByDateRange(start, end),
            eventRepository.observeByDateRange(start, end),
            actualActivityRepository.observeByDateRange(start, end),
            taskRepository.observeActiveTasks(),
            p3GrowthRepository.observeActiveLifeDomains(),
        ) { weekBlocks, weekEvents, weekActivities, tasks, domains ->
            RangeSnapshot(
                date = date,
                weekDates = weekDates,
                weekBlocks = weekBlocks,
                weekEvents = weekEvents,
                weekActivities = weekActivities,
                tasks = tasks,
                lifeDomains = domains,
            )
        }
    }

    private val headerControlsFlow = combine(viewModeFlow, dailyFilterFlow, errorFlow, statusFlow) {
        mode, filter, error, status ->
        ControlsState(mode = mode, filter = filter, error = error, status = status)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        rangeDataFlow,
        headerControlsFlow,
    ) { snapshot, controls ->
        CalendarUiState(
            isLoading = false,
            selectedDate = snapshot.date,
            viewMode = controls.mode,
            dailyFilter = controls.filter,
            weekDates = snapshot.weekDates,
            timeBlocks = snapshot.weekBlocks.filter { it.date == snapshot.date },
            events = snapshot.weekEvents.filter { it.date == snapshot.date },
            actualActivities = snapshot.weekActivities.filter { it.date == snapshot.date },
            weekTimeBlocksByDate = snapshot.weekBlocks.groupBy { it.date },
            weekEventsByDate = snapshot.weekEvents.groupBy { it.date },
            weekActualMinutesByDate = snapshot.weekActivities
                .groupBy { it.date }
                .mapValues { (_, list) -> list.sumOf { it.durationMinutes } },
            availableTasks = snapshot.tasks,
            lifeDomains = snapshot.lifeDomains,
            errorMessage = controls.error,
            statusMessage = controls.status,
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

    fun setDailyFilter(filter: CalendarDailyFilter) {
        dailyFilterFlow.value = filter
    }

    fun createTimeBlock(
        title: String,
        startAt: Long,
        endAt: Long,
        date: String = selectedDateFlow.value,
        taskId: String? = null,
        note: String? = null,
        lifeDomainId: String? = null,
        inheritLifeDomainIfUnspecified: Boolean = true,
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
                    lifeDomainId = lifeDomainId,
                    note = note?.trim()?.ifBlank { null },
                    createdAt = now,
                    updatedAt = now,
                )
                if (taskId != null) {
                    taskRepository.scheduleTimeBlockForTask(
                        taskId = taskId,
                        timeBlock = block,
                        inheritLifeDomainIfUnspecified = inheritLifeDomainIfUnspecified,
                    )
                } else {
                    timeBlockRepository.upsert(block)
                }
            }.onSuccess {
                statusFlow.value = "TimeBlock scheduled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
            }
        }
    }

    fun updateTimeBlock(block: TimeBlock) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.upsert(block.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "TimeBlock updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update TimeBlock"
            }
        }
    }

    fun deleteTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.deleteById(timeBlockId)
            }.onSuccess {
                statusFlow.value = "TimeBlock deleted"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to delete TimeBlock"
            }
        }
    }

    fun createTimeBlockSeries(
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        taskId: String? = null,
        note: String? = null,
        recurrence: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        lifeDomainId: String? = null,
        inheritLifeDomainIfUnspecified: Boolean = true,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val resolvedDomainId = if (taskId != null) {
                    val task = taskRepository.getById(taskId)
                        ?: throw NoSuchElementException("Task not found: $taskId")
                    check(!task.isArchived) { "Cannot schedule TimeBlock for an archived Task" }
                    check(task.status != com.personalos.domain.model.TaskStatus.CANCELLED) {
                        "Cannot schedule TimeBlock for a cancelled Task"
                    }
                    if (lifeDomainId == null && inheritLifeDomainIfUnspecified) {
                        task.lifeDomainId
                    } else {
                        lifeDomainId
                    }
                } else {
                    lifeDomainId
                }
                val (series, blocks) = TimeBlockSeriesHelper.buildSeriesAndInitialBlocks(
                    title = title,
                    baseDate = baseDate,
                    startHm = startHm,
                    endHm = endHm,
                    zoneId = timeProvider.currentZoneId(),
                    taskId = taskId,
                    lifeDomainId = resolvedDomainId,
                    note = note,
                    recurrence = recurrence,
                    recurrenceDays = recurrenceDays,
                    nowMillis = now,
                )
                if (series != null) {
                    timeBlockRepository.createRecurringSeries(series, blocks)
                } else if (taskId != null) {
                    blocks.forEach { block ->
                        taskRepository.scheduleTimeBlockForTask(
                            taskId = taskId,
                            timeBlock = block,
                            inheritLifeDomainIfUnspecified = inheritLifeDomainIfUnspecified,
                        )
                    }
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

    fun updateTimeBlockSeriesFromPivot(
        pivotBlock: TimeBlock,
        title: String,
        newPivotDate: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        lifeDomainId: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
    ) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.updateSeriesAndUpcomingPlanned(
                    pivotBlock = pivotBlock,
                    title = title,
                    newPivotDate = newPivotDate,
                    startHm = startHm,
                    endHm = endHm,
                    taskId = taskId,
                    lifeDomainId = lifeDomainId,
                    note = note,
                    recurrence = recurrence,
                    recurrenceDays = recurrenceDays,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "Recurring schedule updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update recurring schedule"
            }
        }
    }

    fun deleteUpcomingPlannedInSeries(
        seriesId: String,
        pivotDate: String,
    ) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.deleteThisAndUpcomingPlanned(
                    seriesId = seriesId,
                    pivotDate = pivotDate,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess { count ->
                statusFlow.value = "Removed $count upcoming planned block(s)"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to remove upcoming blocks"
            }
        }
    }

    fun deleteAllPlannedInSeries(seriesId: String) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.deleteAllPlannedInSeries(
                    seriesId = seriesId,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess { count ->
                statusFlow.value = "Removed $count planned block(s) in series"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to remove series"
            }
        }
    }

    fun completeTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                completeTimeBlockUseCase(timeBlockId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "TimeBlock completed and logged to ActualActivity"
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

    fun updateEvent(event: Event) {
        viewModelScope.launch {
            runCatching {
                eventRepository.upsert(event.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Event updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Event"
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
        lifeDomainId: String? = null,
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
                    lifeDomainId = lifeDomainId,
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

    fun updateActualActivity(activity: ActualActivity) {
        viewModelScope.launch {
            runCatching {
                actualActivityRepository.upsert(activity.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "ActualActivity updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Activity"
            }
        }
    }

    fun deleteActualActivity(activityId: String) {
        viewModelScope.launch {
            runCatching {
                actualActivityRepository.deleteById(activityId)
            }.onSuccess {
                statusFlow.value = "Activity removed"
                errorFlow.value = null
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
        val weekActivities: List<ActualActivity>,
        val tasks: List<Task>,
        val lifeDomains: List<LifeDomain>,
    )

    private data class ControlsState(
        val mode: CalendarViewMode,
        val filter: CalendarDailyFilter,
        val error: String?,
        val status: String?,
    )
}
