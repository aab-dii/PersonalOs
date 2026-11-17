package com.personalos.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.DailyRecapSummary
import com.personalos.domain.model.Event
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.HabitRepository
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

data class HomeUiState(
    val isLoading: Boolean = true,
    val selectedDate: String = "",
    val recap: DailyRecapSummary? = null,
    val upcomingBlocks: List<TimeBlock> = emptyList(),
    val scheduledEvents: List<Event> = emptyList(),
    val activeHabits: List<Habit> = emptyList(),
    val habitLogsByHabitId: Map<String, HabitLog> = emptyMap(),
    val activeTasks: List<Task> = emptyList(),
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
) : ViewModel() {

    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val recapVisibleFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    private val dayDataFlow = selectedDateFlow.flatMapLatest { date ->
        combine(
            timeBlockRepository.observeByDate(date),
            eventRepository.observeByDate(date),
            actualActivityRepository.observeByDate(date),
            habitRepository.observeActiveHabits(),
            habitRepository.observeLogsByDate(date),
            taskRepository.observeActiveTasks(),
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            DaySnapshot(
                date = date,
                timeBlocks = values[0] as List<TimeBlock>,
                events = values[1] as List<Event>,
                activities = values[2] as List<ActualActivity>,
                habits = values[3] as List<Habit>,
                habitLogs = values[4] as List<HabitLog>,
                tasks = values[5] as List<Task>,
            )
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dayDataFlow,
        recapVisibleFlow,
        errorFlow,
        statusFlow,
    ) { snapshot, recapVisible, error, status ->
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
            recap = recap,
            upcomingBlocks = snapshot.timeBlocks,
            scheduledEvents = snapshot.events,
            activeHabits = snapshot.habits,
            habitLogsByHabitId = snapshot.habitLogs.associateBy { it.habitId },
            activeTasks = snapshot.tasks,
            isRecapSheetVisible = recapVisible,
            errorMessage = error,
            statusMessage = status,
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

    fun completeTimeBlock(timeBlockId: String) {
        viewModelScope.launch {
            runCatching {
                completeTimeBlockUseCase(timeBlockId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Completed and added to actual activities"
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
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                timeBlockRepository.upsert(
                    TimeBlock(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        date = selectedDateFlow.value,
                        startAt = startAt,
                        endAt = endAt,
                        zoneId = timeProvider.currentZoneId(),
                        status = TimeBlockStatus.PLANNED,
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
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                taskRepository.upsert(
                    Task(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        priority = priority,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Task captured"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to capture Task"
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
        val tasks: List<Task>,
    )
}
