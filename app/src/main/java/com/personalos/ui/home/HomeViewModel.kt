package com.personalos.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.DailyRecapSummary
import com.personalos.domain.model.Event
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.HabitRepository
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HomeUpcomingFilter {
    ALL,
    TODAY,
    NEXT_7_DAYS,
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "",
    val displayName: String = "Abdi",
    val recap: DailyRecapSummary? = null,
    val upcomingBlocks: List<TimeBlock> = emptyList(),
    val scheduledEvents: List<Event> = emptyList(),
    val weekUpcomingBlocks: List<TimeBlock> = emptyList(),
    val weekUpcomingEvents: List<Event> = emptyList(),
    val activeHabits: List<Habit> = emptyList(),
    val habitLogsByHabitId: Map<String, HabitLog> = emptyMap(),
    val activeTasks: List<Task> = emptyList(),
    val activeTasksWithBlocks: List<TaskWithTimeBlocks> = emptyList(),
    val lifeDomains: List<LifeDomain> = emptyList(),
    val activeGoals: List<GoalWithMilestones> = emptyList(),
    val upcomingFilter: HomeUpcomingFilter = HomeUpcomingFilter.ALL,
    val showCompleted: Boolean = false,
    val isRecapSheetVisible: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel @Inject constructor(
    private val timeBlockRepository: TimeBlockRepository,
    private val eventRepository: EventRepository,
    private val actualActivityRepository: ActualActivityRepository,
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val completeTimeBlockUseCase: CompleteTimeBlockUseCase,
    private val timeProvider: TimeProvider,
    private val p3GrowthRepository: P3GrowthRepository,
    private val appMetadataDao: AppMetadataDao,
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val upcomingFilterFlow = MutableStateFlow(HomeUpcomingFilter.ALL)
    private val showCompletedFlow = MutableStateFlow(false)
    private val recapVisibleFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.ensureRollingSeriesGenerated(
                    todayIso = timeProvider.todayIsoDate(),
                    nowMillis = timeProvider.nowMillis(),
                )
            }
        }
    }

    private val dayDataFlow = selectedDateFlow.flatMapLatest { date ->
        val weekEnd = DateTimeUtils.toIsoDate(DateTimeUtils.parseIsoDate(date).plusDays(6L))
        combine(
            timeBlockRepository.observeByDate(date),
            eventRepository.observeByDate(date),
            actualActivityRepository.observeByDate(date),
            habitRepository.observeActiveHabits(),
            habitRepository.observeLogsByDate(date),
            taskRepository.observeActiveTasksWithTimeBlocks(),
            p3GrowthRepository.observeActiveLifeDomains(),
            timeBlockRepository.observeByDateRange(date, weekEnd),
            eventRepository.observeByDateRange(date, weekEnd),
            p3GrowthRepository.observeActiveGoalsWithMilestones(),
            appMetadataDao.observeByKey("profile_display_name"),
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            DaySnapshot(
                date = date,
                timeBlocks = values[0] as List<TimeBlock>,
                events = values[1] as List<Event>,
                activities = values[2] as List<ActualActivity>,
                habits = values[3] as List<Habit>,
                habitLogs = values[4] as List<HabitLog>,
                tasksWithBlocks = values[5] as List<TaskWithTimeBlocks>,
                lifeDomains = values[6] as List<LifeDomain>,
                weekUpcomingBlocks = values[7] as List<TimeBlock>,
                weekUpcomingEvents = values[8] as List<Event>,
                activeGoals = values[9] as List<GoalWithMilestones>,
                displayName = (values[10] as? com.personalos.data.local.entity.AppMetadataEntity)
                    ?.value
                    ?.trim()
                    ?.ifBlank { null }
                    ?: "Abdi",
            )
        }
    }

    private val controlsFlow = combine(
        upcomingFilterFlow,
        showCompletedFlow,
        recapVisibleFlow,
        errorFlow,
        statusFlow,
    ) { filter, showCompleted, recapVisible, error, status ->
        HomeControls(filter, showCompleted, recapVisible, error, status)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dayDataFlow,
        controlsFlow,
    ) { snapshot, controls ->
        val recap = DailyRecapSummary.create(
            date = snapshot.date,
            timeBlocks = snapshot.timeBlocks,
            events = snapshot.events,
            actualActivities = snapshot.activities,
            activeHabits = snapshot.habits,
            habitLogsForDate = snapshot.habitLogs,
        )
        HomeUiState(
            isLoading = false,
            selectedDate = snapshot.date,
            displayName = snapshot.displayName,
            recap = recap,
            upcomingBlocks = snapshot.timeBlocks,
            scheduledEvents = snapshot.events,
            weekUpcomingBlocks = snapshot.weekUpcomingBlocks,
            weekUpcomingEvents = snapshot.weekUpcomingEvents,
            activeHabits = snapshot.habits,
            habitLogsByHabitId = snapshot.habitLogs.associateBy { it.habitId },
            activeTasks = snapshot.tasksWithBlocks.map { it.task },
            activeTasksWithBlocks = snapshot.tasksWithBlocks,
            lifeDomains = snapshot.lifeDomains,
            activeGoals = snapshot.activeGoals,
            upcomingFilter = controls.upcomingFilter,
            showCompleted = controls.showCompleted,
            isRecapSheetVisible = controls.recapVisible,
            errorMessage = controls.error,
            statusMessage = controls.status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(
            isLoading = true,
            selectedDate = selectedDateFlow.value,
        ),
    )

    fun setRecapVisible(visible: Boolean) {
        recapVisibleFlow.value = visible
    }

    fun setUpcomingFilter(filter: HomeUpcomingFilter) {
        upcomingFilterFlow.value = filter
    }

    fun toggleShowCompleted() {
        showCompletedFlow.value = !showCompletedFlow.value
    }

    fun completeTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                completeTimeBlockUseCase(timeBlockId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "TimeBlock completed & logged to ActualActivity"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to complete TimeBlock"
            }
        }
    }

    fun skipTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.updateStatus(
                    id = timeBlockId,
                    targetStatus = TimeBlockStatus.SKIPPED,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock skipped"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to skip TimeBlock"
            }
        }
    }

    fun cancelTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                timeBlockRepository.updateStatus(
                    id = timeBlockId,
                    targetStatus = TimeBlockStatus.CANCELLED,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock cancelled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to cancel TimeBlock"
            }
        }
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
                statusFlow.value = "TimeBlock removed"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to remove TimeBlock"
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

    fun quickToggleBinaryHabit(habitId: String) {
        viewModelScope.launch {
            runCatching {
                val date = selectedDateFlow.value
                val current = habitRepository.getLogForDate(habitId, date)
                val nextValue = if (current?.isCompleted == true) 0.0 else 1.0
                habitRepository.recordHabitLog(
                    habitId = habitId,
                    date = date,
                    recordedValue = nextValue,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "Habit updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Habit"
            }
        }
    }

    fun quickCreateTimeBlock(
        title: String,
        startAt: Long,
        endAt: Long,
        date: String = selectedDateFlow.value,
        taskId: String? = null,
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
                        taskId = taskId,
                        lifeDomainId = lifeDomainId,
                        note = note?.trim()?.ifBlank { null },
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock planned"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to plan TimeBlock"
            }
        }
    }

    fun quickRecordActivity(
        name: String,
        durationMinutes: Long,
        category: String? = null,
        note: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                require(durationMinutes > 0L) { "Duration must be positive" }
                actualActivityRepository.upsert(
                    ActualActivity.spontaneous(
                        name = name,
                        date = selectedDateFlow.value,
                        durationMillis = durationMinutes * 60_000L,
                        zoneId = timeProvider.currentZoneId(),
                        nowMillis = timeProvider.nowMillis(),
                        category = category,
                        note = note,
                        lifeDomainId = lifeDomainId,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Activity recorded"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to record Activity"
            }
        }
    }

    fun quickCreateTask(
        title: String,
        priority: TaskPriority = TaskPriority.MEDIUM,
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
                errorFlow.value = err.message ?: "Unable to capture Task"
            }
        }
    }

    fun updateTaskStatus(taskId: String, status: TaskStatus) {
        viewModelScope.launch {
            runCatching {
                taskRepository.updateStatus(taskId, status, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Task status updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Task"
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            runCatching {
                taskRepository.upsert(task.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Task updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Task"
            }
        }
    }

    fun archiveTask(taskId: String) {
        viewModelScope.launch {
            runCatching {
                taskRepository.archiveTask(taskId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Task archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Task"
            }
        }
    }

    fun scheduleTimeBlockSeries(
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
                    check(task.status != TaskStatus.CANCELLED) {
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

    fun scheduleTimeBlockForTask(
        taskId: String,
        blockTitle: String,
        date: String,
        startAt: Long,
        endAt: Long,
        note: String? = null,
        lifeDomainId: String? = null,
        inheritLifeDomainIfUnspecified: Boolean = true,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                taskRepository.scheduleTimeBlockForTask(
                    taskId = taskId,
                    timeBlock = TimeBlock(
                        id = IdGenerator.newId(),
                        title = blockTitle.trim(),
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
                    ),
                    inheritLifeDomainIfUnspecified = inheritLifeDomainIfUnspecified,
                )
            }.onSuccess {
                statusFlow.value = "TimeBlock scheduled for Task"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
            }
        }
    }

    fun quickCreateEvent(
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
                eventRepository.upsert(
                    Event(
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
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Event scheduled"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule Event"
            }
        }
    }

    fun quickCreateHabit(
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val habitId = IdGenerator.newId()
                val resolvedTarget = if (trackingType == HabitTrackingType.BINARY) 1.0 else targetValue
                val normalizedUnit = if (trackingType == HabitTrackingType.BINARY) null else unit?.trim()?.ifBlank { null }
                habitRepository.createHabitWithInitialTarget(
                    habit = Habit(
                        id = habitId,
                        name = name.trim(),
                        trackingType = trackingType,
                        frequency = frequency,
                        unit = normalizedUnit,
                        lifeDomainId = lifeDomainId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                    initialTarget = HabitTargetHistory(
                        id = IdGenerator.newId(),
                        habitId = habitId,
                        targetValue = resolvedTarget,
                        frequency = frequency,
                        unit = normalizedUnit,
                        effectiveFrom = selectedDateFlow.value,
                        createdAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Habit created"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to create Habit"
            }
        }
    }

    fun quickCreateJournalEntry(
        title: String?,
        content: String,
        moodTag: String?,
        lifeDomainId: String?,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertJournalEntry(
                    JournalEntry(
                        id = IdGenerator.newId(),
                        date = selectedDateFlow.value,
                        title = title?.trim()?.ifBlank { null },
                        content = content.trim(),
                        moodTag = moodTag?.trim()?.ifBlank { null },
                        lifeDomainId = lifeDomainId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Journal entry saved"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save journal entry"
            }
        }
    }

    fun clearMessages() {
        errorFlow.value = null
        statusFlow.value = null
    }

    private data class DaySnapshot(
        val date: String,
        val timeBlocks: List<TimeBlock>,
        val events: List<Event>,
        val activities: List<ActualActivity>,
        val habits: List<Habit>,
        val habitLogs: List<HabitLog>,
        val tasksWithBlocks: List<TaskWithTimeBlocks>,
        val lifeDomains: List<LifeDomain>,
        val weekUpcomingBlocks: List<TimeBlock>,
        val weekUpcomingEvents: List<Event>,
        val activeGoals: List<GoalWithMilestones>,
        val displayName: String,
    )

    private data class HomeControls(
        val upcomingFilter: HomeUpcomingFilter,
        val showCompleted: Boolean,
        val recapVisible: Boolean,
        val error: String?,
        val status: String?,
    )
}
