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
import com.personalos.domain.model.MissionEvaluationSummary
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.HabitRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TimeBlockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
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
    GOALS,
    JOURNAL,
    REFLECTION,
    LEARNING,
    SKILLS,
}

enum class TaskListFilter {
    ALL,
    IN_PROGRESS,
    TO_DO,
    HIGH_PRIORITY,
}

enum class EvaluationRangePreset(val label: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom"),
}

data class HabitItemUi(
    val habit: Habit,
    val effectiveTarget: HabitTargetHistory?,
    val todayLog: HabitLog?,
    val targetHistory: List<HabitTargetHistory> = emptyList(),
    val recentLogs: List<HabitLog> = emptyList(),
)

private data class HabitDetailsTriple(
    val habit: Habit,
    val history: List<HabitTargetHistory>,
    val logs: List<HabitLog>,
)

private data class P1GrowthData(
    val habits: List<HabitDetailsTriple>,
    val logs: List<HabitLog>,
    val tasks: List<TaskWithTimeBlocks>,
)

private data class P3GrowthData(
    val lifeDomains: List<LifeDomain>,
    val goals: List<GoalWithMilestones>,
    val journalEntries: List<JournalEntry>,
    val reflections: List<ReflectionEntry>,
    val learningItems: List<LearningItem>,
    val skills: List<SkillCompetency>,
)

private data class GrowthControls(
    val section: GrowthSection,
    val date: String,
    val searchQuery: String,
    val taskFilter: TaskListFilter,
    val error: String?,
    val status: String?,
)

data class GrowthUiState(
    val isLoading: Boolean = true,
    val selectedSection: GrowthSection = GrowthSection.HABITS,
    val selectedDate: String = "",
    val searchQuery: String = "",
    val taskFilter: TaskListFilter = TaskListFilter.ALL,
    val habits: List<HabitItemUi> = emptyList(),
    val tasks: List<TaskWithTimeBlocks> = emptyList(),
    val lifeDomains: List<LifeDomain> = emptyList(),
    val goals: List<GoalWithMilestones> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val reflections: List<ReflectionEntry> = emptyList(),
    val learningItems: List<LearningItem> = emptyList(),
    val skills: List<SkillCompetency> = emptyList(),
    val evaluationRangePreset: EvaluationRangePreset = EvaluationRangePreset.THIS_WEEK,
    val missionEvaluation: MissionEvaluationSummary? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class GrowthViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val p3GrowthRepository: P3GrowthRepository,
    private val timeBlockRepository: TimeBlockRepository,
    private val actualActivityRepository: ActualActivityRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val sectionFlow = MutableStateFlow(GrowthSection.HABITS)
    private val selectedDateFlow = MutableStateFlow(timeProvider.todayIsoDate())
    private val searchQueryFlow = MutableStateFlow("")
    private val taskFilterFlow = MutableStateFlow(TaskListFilter.ALL)
    private val evaluationPresetFlow = MutableStateFlow(EvaluationRangePreset.THIS_WEEK)
    private val evaluationCustomRangeFlow = MutableStateFlow(
        run {
            val today = DateTimeUtils.parseIsoDate(timeProvider.todayIsoDate())
            DateTimeUtils.toIsoDate(today.withDayOfMonth(1)) to DateTimeUtils.toIsoDate(today)
        },
    )
    private val errorFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    private val habitsWithDetailsFlow = selectedDateFlow.flatMapLatest { date ->
        val startDate = DateTimeUtils.toIsoDate(DateTimeUtils.parseIsoDate(date).minusDays(14L))
        habitRepository.observeActiveHabits().flatMapLatest { habits ->
            if (habits.isEmpty()) {
                MutableStateFlow(emptyList())
            } else {
                val itemFlows = habits.map { habit ->
                    combine(
                        habitRepository.observeTargetHistory(habit.id),
                        habitRepository.observeLogsForHabitInRange(habit.id, startDate, date),
                    ) { history, recentLogs ->
                        HabitDetailsTriple(
                            habit = habit,
                            history = history.sortedByDescending { it.effectiveFrom },
                            logs = recentLogs.sortedByDescending { it.date },
                        )
                    }
                }
                combine(itemFlows) { array -> array.toList() }
            }
        }
    }

    private val logsFlow = selectedDateFlow.flatMapLatest { date ->
        habitRepository.observeLogsByDate(date)
    }

    private val p1DataFlow = combine(
        habitsWithDetailsFlow,
        logsFlow,
        taskRepository.observeActiveTasksWithTimeBlocks(),
    ) { habits, logs, tasks ->
        P1GrowthData(habits = habits, logs = logs, tasks = tasks)
    }

    private val p3CoreFlow = combine(
        p3GrowthRepository.observeActiveLifeDomains(),
        p3GrowthRepository.observeActiveGoalsWithMilestones(),
        p3GrowthRepository.observeActiveJournalEntries(),
    ) { domains, goals, journals ->
        Triple(domains, goals, journals)
    }

    private val p3DataFlow = combine(
        p3CoreFlow,
        p3GrowthRepository.observeActiveReflections(),
        p3GrowthRepository.observeActiveLearningItems(),
        p3GrowthRepository.observeActiveSkills(),
    ) { core, reflections, learning, skills ->
        P3GrowthData(
            lifeDomains = core.first,
            goals = core.second,
            journalEntries = core.third,
            reflections = reflections,
            learningItems = learning,
            skills = skills,
        )
    }

    private val controlsCoreFlow = combine(
        sectionFlow,
        selectedDateFlow,
        searchQueryFlow,
        taskFilterFlow,
    ) { section, date, query, filter ->
        GrowthControls(
            section = section,
            date = date,
            searchQuery = query,
            taskFilter = filter,
            error = null,
            status = null,
        )
    }

    private val controlsFlow = combine(
        controlsCoreFlow,
        errorFlow,
        statusFlow,
    ) { core, err, status ->
        core.copy(error = err, status = status)
    }

    private val evaluationRangeFlow = combine(
        selectedDateFlow,
        evaluationPresetFlow,
        evaluationCustomRangeFlow,
    ) { date, preset, customRange ->
        val anchor = DateTimeUtils.parseIsoDate(date)
        val (start, end) = when (preset) {
            EvaluationRangePreset.THIS_WEEK -> {
                val weekStart = anchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                DateTimeUtils.toIsoDate(weekStart) to DateTimeUtils.toIsoDate(weekStart.plusDays(6))
            }
            EvaluationRangePreset.THIS_MONTH -> {
                DateTimeUtils.toIsoDate(anchor.withDayOfMonth(1)) to
                    DateTimeUtils.toIsoDate(anchor.withDayOfMonth(anchor.lengthOfMonth()))
            }
            EvaluationRangePreset.CUSTOM -> {
                if (customRange.first <= customRange.second) customRange else customRange.second to customRange.first
            }
        }
        Triple(preset, start, end)
    }

    private val missionEvaluationFlow = evaluationRangeFlow.flatMapLatest { (preset, start, end) ->
        combine(
            p3GrowthRepository.observeAllLifeDomains(),
            timeBlockRepository.observeByDateRange(start, end),
            actualActivityRepository.observeByDateRange(start, end),
        ) { allDomains, blocks, activities ->
            preset to MissionEvaluationSummary.create(
                startDate = start,
                endDate = end,
                domains = allDomains,
                timeBlocks = blocks,
                actualActivities = activities,
            )
        }
    }

    val uiState: StateFlow<GrowthUiState> = combine(
        controlsFlow,
        p1DataFlow,
        p3DataFlow,
        missionEvaluationFlow,
    ) { controls, p1, p3, evaluationPair ->
        val logsByHabit = p1.logs.associateBy { it.habitId }
        val habitItems = p1.habits.map { details ->
            HabitItemUi(
                habit = details.habit,
                effectiveTarget = HabitTargetHistory.resolveEffectiveTarget(details.history, controls.date),
                todayLog = logsByHabit[details.habit.id],
                targetHistory = details.history,
                recentLogs = details.logs,
            )
        }

        GrowthUiState(
            isLoading = false,
            selectedSection = controls.section,
            selectedDate = controls.date,
            searchQuery = controls.searchQuery,
            taskFilter = controls.taskFilter,
            habits = habitItems,
            tasks = p1.tasks,
            lifeDomains = p3.lifeDomains,
            goals = p3.goals,
            journalEntries = p3.journalEntries,
            reflections = p3.reflections,
            learningItems = p3.learningItems,
            skills = p3.skills,
            evaluationRangePreset = evaluationPair.first,
            missionEvaluation = evaluationPair.second,
            errorMessage = controls.error,
            statusMessage = controls.status,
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

    fun setEvaluationPreset(preset: EvaluationRangePreset) {
        evaluationPresetFlow.value = preset
    }

    fun setEvaluationCustomRange(startDate: String, endDate: String) {
        runCatching {
            DateTimeUtils.parseIsoDate(startDate.trim())
            DateTimeUtils.parseIsoDate(endDate.trim())
            evaluationCustomRangeFlow.value = startDate.trim() to endDate.trim()
            evaluationPresetFlow.value = EvaluationRangePreset.CUSTOM
            errorFlow.value = null
        }.onFailure { err ->
            errorFlow.value = err.message ?: "Use ISO date format YYYY-MM-DD"
        }
    }

    fun selectDate(isoDate: String) {
        selectedDateFlow.value = isoDate
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun setTaskFilter(filter: TaskListFilter) {
        taskFilterFlow.value = filter
    }

    fun clearSearchAndFilters() {
        searchQueryFlow.value = ""
        taskFilterFlow.value = TaskListFilter.ALL
    }

    fun createHabit(
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String? = null,
        description: String? = null,
        lifeDomainId: String? = null,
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
                    lifeDomainId = lifeDomainId,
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
                val task = Task(
                    id = IdGenerator.newId(),
                    title = title.trim(),
                    description = description?.trim()?.ifBlank { null },
                    status = TaskStatus.NOT_STARTED,
                    priority = priority,
                    deadlineDate = normalizedDeadline,
                    recurrencePattern = recurrencePattern,
                    recurrenceDays = RecurrencePattern.normalizeRecurrenceDays(recurrenceDays),
                    lifeDomainId = lifeDomainId,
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

    fun scheduleTimeBlockSeriesForTask(
        taskId: String,
        blockTitle: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        note: String? = null,
        recurrence: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceDays: String? = null,
        lifeDomainId: String? = null,
        inheritLifeDomainIfUnspecified: Boolean = true,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val task = taskRepository.getById(taskId)
                    ?: throw NoSuchElementException("Task not found: $taskId")
                check(!task.isArchived) { "Cannot schedule TimeBlock for an archived Task" }
                check(task.status != TaskStatus.CANCELLED) {
                    "Cannot schedule TimeBlock for a cancelled Task"
                }
                val resolvedDomainId = if (lifeDomainId == null && inheritLifeDomainIfUnspecified) {
                    task.lifeDomainId
                } else {
                    lifeDomainId
                }
                val (series, blocks) = TimeBlockSeriesHelper.buildSeriesAndInitialBlocks(
                    title = blockTitle,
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
                } else {
                    blocks.forEach { block ->
                        taskRepository.scheduleTimeBlockForTask(
                            taskId = taskId,
                            timeBlock = block,
                            inheritLifeDomainIfUnspecified = inheritLifeDomainIfUnspecified,
                        )
                    }
                }
            }.onSuccess {
                statusFlow.value = if (recurrence != RecurrencePattern.NONE) {
                    "Recurring TimeBlock series scheduled for Task"
                } else {
                    "TimeBlock scheduled for Task"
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
                val block = TimeBlock(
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
                )
                taskRepository.scheduleTimeBlockForTask(
                    taskId = taskId,
                    timeBlock = block,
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

    fun createGoal(
        title: String,
        description: String? = null,
        targetDate: String? = null,
        lifeDomainId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                val normalizedTarget = targetDate?.trim()?.ifBlank { null }
                if (normalizedTarget != null) {
                    DateTimeUtils.parseIsoDate(normalizedTarget)
                }
                p3GrowthRepository.upsertGoal(
                    Goal(
                        id = IdGenerator.newId(),
                        title = title.trim(),
                        description = description?.trim()?.ifBlank { null },
                        lifeDomainId = lifeDomainId,
                        targetDate = normalizedTarget,
                        status = GoalStatus.ACTIVE,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Goal created"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to create Goal"
            }
        }
    }

    fun updateGoal(goal: Goal) {
        viewModelScope.launch {
            runCatching {
                goal.targetDate?.let { DateTimeUtils.parseIsoDate(it) }
                p3GrowthRepository.upsertGoal(goal.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Goal updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Goal"
            }
        }
    }

    fun updateGoalStatus(goalId: String, status: GoalStatus) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.updateGoalStatus(goalId, status, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Goal status updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Goal"
            }
        }
    }

    fun archiveGoal(goalId: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveGoal(goalId, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Goal archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Goal"
            }
        }
    }

    fun addMilestone(goalId: String, title: String, sortOrder: Int = 0) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertMilestone(
                    Milestone(
                        id = IdGenerator.newId(),
                        goalId = goalId,
                        title = title.trim(),
                        sortOrder = sortOrder,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Milestone added"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Milestone"
            }
        }
    }

    fun toggleMilestone(milestoneId: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.toggleMilestoneCompleted(milestoneId, timeProvider.nowMillis())
            }.onSuccess {
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Milestone"
            }
        }
    }

    fun createJournalEntry(
        title: String?,
        content: String,
        moodTag: String? = null,
        lifeDomainId: String? = null,
        goalId: String? = null,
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
                        goalId = goalId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Journal entry saved"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save Journal entry"
            }
        }
    }

    fun updateJournalEntry(entry: JournalEntry) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertJournalEntry(entry.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Journal entry updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Journal entry"
            }
        }
    }

    fun archiveJournalEntry(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveJournalEntry(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Journal entry archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Journal entry"
            }
        }
    }

    fun createReflection(
        templateType: ReflectionTemplateType,
        title: String,
        responseContent: String,
        lifeDomainId: String? = null,
        goalId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertReflectionEntry(
                    ReflectionEntry(
                        id = IdGenerator.newId(),
                        date = selectedDateFlow.value,
                        templateType = templateType,
                        title = title.trim().ifBlank { templateType.displayName },
                        promptsSummary = templateType.defaultPrompt,
                        responseContent = responseContent.trim(),
                        lifeDomainId = lifeDomainId,
                        goalId = goalId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Reflection saved"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to save Reflection"
            }
        }
    }

    fun archiveReflection(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveReflectionEntry(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Reflection archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Reflection"
            }
        }
    }

    fun createLearningItem(
        topic: String,
        resourceReference: String? = null,
        notes: String? = null,
        status: LearningStatus = LearningStatus.TO_LEARN,
        progressPercent: Int = 0,
        lifeDomainId: String? = null,
        goalId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertLearningItem(
                    LearningItem(
                        id = IdGenerator.newId(),
                        topic = topic.trim(),
                        resourceReference = resourceReference?.trim()?.ifBlank { null },
                        notes = notes?.trim()?.ifBlank { null },
                        status = status,
                        progressPercent = progressPercent.coerceIn(0, 100),
                        lifeDomainId = lifeDomainId,
                        goalId = goalId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Learning topic added"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Learning topic"
            }
        }
    }

    fun updateLearningItem(item: LearningItem) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertLearningItem(item.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Learning item updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Learning item"
            }
        }
    }

    fun updateLearningProgress(
        itemId: String,
        status: LearningStatus,
        progressPercent: Int,
    ) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.updateLearningProgress(
                    itemId = itemId,
                    status = status,
                    progressPercent = progressPercent,
                    nowMillis = timeProvider.nowMillis(),
                )
            }.onSuccess {
                statusFlow.value = "Learning progress updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Learning progress"
            }
        }
    }

    fun archiveLearningItem(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveLearningItem(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Learning topic archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Learning topic"
            }
        }
    }

    fun createSkill(
        name: String,
        level: SkillProficiencyLevel = SkillProficiencyLevel.BEGINNER,
        practiceNotes: String? = null,
        lifeDomainId: String? = null,
        goalId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val now = timeProvider.nowMillis()
                p3GrowthRepository.upsertSkill(
                    SkillCompetency(
                        id = IdGenerator.newId(),
                        name = name.trim(),
                        level = level,
                        practiceNotes = practiceNotes?.trim()?.ifBlank { null },
                        lifeDomainId = lifeDomainId,
                        goalId = goalId,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
            }.onSuccess {
                statusFlow.value = "Skill added"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to add Skill"
            }
        }
    }

    fun updateSkill(skill: SkillCompetency) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.upsertSkill(skill.copy(updatedAt = timeProvider.nowMillis()))
            }.onSuccess {
                statusFlow.value = "Skill updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Skill"
            }
        }
    }

    fun updateSkillLevel(skillId: String, level: SkillProficiencyLevel) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.updateSkillLevel(skillId, level, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Skill level updated"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to update Skill"
            }
        }
    }

    fun archiveSkill(id: String) {
        viewModelScope.launch {
            runCatching {
                p3GrowthRepository.archiveSkill(id, timeProvider.nowMillis())
            }.onSuccess {
                statusFlow.value = "Skill archived"
                errorFlow.value = null
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Unable to archive Skill"
            }
        }
    }

    fun clearMessages() {
        errorFlow.value = null
        statusFlow.value = null
    }
}
