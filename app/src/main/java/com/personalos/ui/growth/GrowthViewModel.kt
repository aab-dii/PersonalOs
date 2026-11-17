package com.personalos.ui.growth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.repository.HabitRepository
import com.personalos.domain.repository.TaskRepository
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

enum class GrowthSection {
    HABITS,
    TASKS,
}

data class HabitItemUi(
    val habit: Habit,
    val effectiveTarget: HabitTargetHistory?,
    val todayLog: HabitLog?,
)

data class GrowthUiState(
    val isLoading: Boolean = true,
    val selectedSection: GrowthSection = GrowthSection.HABITS,
    val selectedDate: String = "",
    val habits: List<HabitItemUi> = emptyList(),
    val tasks: List<TaskWithTimeBlocks> = emptyList(),
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class GrowthViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val sectionFlow = MutableStateFlow(GrowthSection.HABITS)
    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    private val habitsWithTargetsFlow = habitRepository.observeActiveHabits().flatMapLatest { habits ->
        if (habits.isEmpty()) {
            MutableStateFlow(emptyList())
        } else {
            val targetFlows = habits.map { habit -> habitRepository.observeTargetHistory(habit.id) }
            combine(targetFlows) { historiesArray ->
                habits.mapIndexed { index, habit -> habit to historiesArray[index] }
            }
        }
    }

    private val logsFlow = selectedDateFlow.flatMapLatest { date ->
        habitRepository.observeLogsByDate(date)
    }

    val uiState: StateFlow<GrowthUiState> = combine(
        sectionFlow,
        selectedDateFlow,
        habitsWithTargetsFlow,
        logsFlow,
        taskRepository.observeActiveTasksWithTimeBlocks(),
        errorFlow,
        statusFlow,
    ) { values ->
        val section = values[0] as GrowthSection
        val date = values[1] as String
        @Suppress("UNCHECKED_CAST")
        val habitPairs = values[2] as List<Pair<Habit, List<HabitTargetHistory>>>
        @Suppress("UNCHECKED_CAST")
        val logs = values[3] as List<HabitLog>
        @Suppress("UNCHECKED_CAST")
        val tasks = values[4] as List<TaskWithTimeBlocks>
        val error = values[5] as String?
        val status = values[6] as String?

        val logsByHabit = logs.associateBy { it.habitId }
        val habitItems = habitPairs.map { (habit, history) ->
            HabitItemUi(
                habit = habit,
                effectiveTarget = HabitTargetHistory.resolveEffectiveTarget(history, date),
                todayLog = logsByHabit[habit.id],
            )
        }

        GrowthUiState(
            isLoading = false,
            selectedSection = section,
            selectedDate = date,
            habits = habitItems,
            tasks = tasks,
            errorMessage = error,
            statusMessage = status,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GrowthUiState(
            isLoading = true,
            selectedDate = selectedDateFlow.value,
        ),
    )

    fun selectSection(section: GrowthSection) {
        sectionFlow.value = section
    }

    fun selectDate(isoDate: String) {
        selectedDateFlow.value = isoDate
    }

    fun createHabit(
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String? = null,
        description: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val habitId = IdGenerator.newId()
                val resolvedTarget = if (trackingType == HabitTrackingType.BINARY) 1.0 else targetValue
                val normalizedUnit = if (trackingType == HabitTrackingType.BINARY) null else unit?.trim()?.ifBlank { null }
                val habit = Habit(
                    id = habitId,
                    name = name.trim(),
                    description = description?.trim()?.ifBlank { null },
                    trackingType = trackingType,
                    frequency = frequency,
                    unit = normalizedUnit,
                    createdAt = now,
                    updatedAt = now,
                )
                val initialTarget = HabitTargetHistory(
                    id = IdGenerator.newId(),
                    habitId = habitId,
                    targetValue = resolvedTarget,
                    frequency = frequency,
                    unit = normalizedUnit,
                    effectiveFrom = selectedDateFlow.value,
                    createdAt = now,
                )
                habitRepository.createHabitWithInitialTarget(habit, initialTarget)
            }.onSuccess {
                statusFlow.value = "Habit created"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to create Habit"
            }
        }
    }

    fun recordHabitProgress(
        habitId: String,
        recordedValue: Double,
    ) {
        viewModelScope.launch {
            runCatching {
                habitRepository.recordHabitLog(
                    habitId = habitId,
                    date = selectedDateFlow.value,
                    recordedValue = recordedValue,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "Habit logged"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to log Habit"
            }
        }
    }

    fun updateHabitTarget(
        habitId: String,
        newTargetValue: Double,
        frequency: HabitFrequency,
        unit: String?,
    ) {
        viewModelScope.launch {
            runCatching {
                habitRepository.updateHabitTarget(
                    habitId = habitId,
                    newTargetValue = newTargetValue,
                    frequency = frequency,
                    unit = unit,
                    effectiveFrom = selectedDateFlow.value,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "Habit target updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update target"
            }
        }
    }

    fun archiveHabit(habitId: String) {
        viewModelScope.launch {
            runCatching {
                habitRepository.archiveHabit(habitId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Habit archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Habit"
            }
        }
    }

    fun createTask(
        title: String,
        priority: TaskPriority,
        deadlineDate: String? = null,
        description: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val normalizedDeadline = deadlineDate?.trim()?.ifBlank { null }
                if (normalizedDeadline != null) {
                    DateTimeUtils.parseIsoDate(normalizedDeadline)
                }
                val task = Task(
                    id = IdGenerator.newId(),
                    title = title.trim(),
                    description = description?.trim()?.ifBlank { null },
                    status = TaskStatus.NOT_STARTED,
                    priority = priority,
                    deadlineDate = normalizedDeadline,
                    createdAt = now,
                    updatedAt = now,
                )
                taskRepository.upsert(task)
            }.onSuccess {
                statusFlow.value = "Task created"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to create Task"
            }
        }
    }

    fun updateTaskStatus(
        taskId: String,
        status: TaskStatus,
    ) {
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

    fun scheduleTimeBlockForTask(
        taskId: String,
        blockTitle: String,
        date: String,
        startAt: Long,
        endAt: Long,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val block = TimeBlock(
                    id = IdGenerator.newId(),
                    title = blockTitle.trim(),
                    date = date,
                    startAt = startAt,
                    endAt = endAt,
                    zoneId = timeProvider.currentZoneId(),
                    status = TimeBlockStatus.PLANNED,
                    taskId = taskId,
                    createdAt = now,
                    updatedAt = now,
                )
                taskRepository.scheduleTimeBlockForTask(taskId, block)
            }.onSuccess {
                statusFlow.value = "TimeBlock scheduled for Task"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to schedule TimeBlock"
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

    fun clearMessages() {
        errorFlow.value = null
        statusFlow.value = null
    }
}
