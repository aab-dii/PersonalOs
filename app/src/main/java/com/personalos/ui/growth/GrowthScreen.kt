package com.personalos.ui.growth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.ui.components.ActivityCardTone
import com.personalos.ui.components.AddScheduleFullScreenSheet
import com.personalos.ui.components.AddScheduleMode
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.FeedbackBanner
import com.personalos.ui.components.FeedbackTone
import com.personalos.ui.components.GradientHeroCard
import com.personalos.ui.components.GradientModalSurface
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SkeletonLoadingCard
import com.personalos.ui.components.SoftAccentButton
import com.personalos.ui.components.SoftButtonSize
import com.personalos.ui.components.SoftConfirmationDialog
import com.personalos.ui.components.SoftIconButton
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftOutlinedTextField
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.SoftToneButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.TaskDetailAndEditDialog
import com.personalos.ui.components.TaskFormDialog
import com.personalos.ui.components.UiDateTimeFormatter
import com.personalos.ui.components.activityToneColorsFor
import com.personalos.ui.components.v2PrimaryAccentColor
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun GrowthRoute(
    onShowBottomBar: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GrowthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GrowthScreen(
        state = state,
        onShowBottomBar = onShowBottomBar,
        onSelectSection = viewModel::selectSection,
        onSearchQueryChange = viewModel::setSearchQuery,
        onSelectTaskFilter = viewModel::setTaskFilter,
        onClearSearchAndFilters = viewModel::clearSearchAndFilters,
        onCreateHabit = viewModel::createHabit,
        onRecordHabitProgress = viewModel::recordHabitProgress,
        onUpdateHabitTarget = viewModel::updateHabitTarget,
        onArchiveHabit = viewModel::archiveHabit,
        onCreateTask = viewModel::createTask,
        onUpdateTask = viewModel::updateTask,
        onUpdateTaskStatus = viewModel::updateTaskStatus,
        onScheduleTimeBlockForTask = { taskId, title, date, startHm, endHm, note, lifeDomainId, inheritIfUnspecified ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, ZoneId.systemDefault().id)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, ZoneId.systemDefault().id)
            if (start != null && end != null && end > start) {
                viewModel.scheduleTimeBlockForTask(
                    taskId = taskId,
                    blockTitle = title,
                    date = date,
                    startAt = start,
                    endAt = end,
                    note = note,
                    lifeDomainId = lifeDomainId,
                    inheritLifeDomainIfUnspecified = inheritIfUnspecified,
                )
            }
        },
        onScheduleTimeBlockSeriesForTask = viewModel::scheduleTimeBlockSeriesForTask,
        onSelectEvaluationPreset = viewModel::setEvaluationPreset,
        onApplyCustomEvaluationRange = viewModel::setEvaluationCustomRange,
        onArchiveTask = viewModel::archiveTask,
        onCreateGoal = viewModel::createGoal,
        onUpdateGoal = viewModel::updateGoal,
        onUpdateGoalStatus = viewModel::updateGoalStatus,
        onArchiveGoal = viewModel::archiveGoal,
        onAddMilestone = { goalId, title -> viewModel.addMilestone(goalId, title) },
        onToggleMilestone = viewModel::toggleMilestone,
        onCreateJournal = { title, content, mood, domainId ->
            viewModel.createJournalEntry(title, content, mood, domainId)
        },
        onUpdateJournal = viewModel::updateJournalEntry,
        onArchiveJournal = viewModel::archiveJournalEntry,
        onCreateReflection = { type, title, response, domainId ->
            viewModel.createReflection(type, title, response, domainId)
        },
        onArchiveReflection = viewModel::archiveReflection,
        onCreateLearning = { topic, resource, notes, domainId ->
            viewModel.createLearningItem(topic, resource, notes, lifeDomainId = domainId)
        },
        onUpdateLearningItem = viewModel::updateLearningItem,
        onUpdateLearningProgress = viewModel::updateLearningProgress,
        onArchiveLearning = viewModel::archiveLearningItem,
        onCreateSkill = { name, level, notes, domainId ->
            viewModel.createSkill(name, level, notes, lifeDomainId = domainId)
        },
        onUpdateSkill = viewModel::updateSkill,
        onUpdateSkillLevel = viewModel::updateSkillLevel,
        onArchiveSkill = viewModel::archiveSkill,
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

@Composable
fun GrowthScreen(
    state: GrowthUiState,
    onSelectSection: (GrowthSection) -> Unit,
    onCreateHabit: (
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String?,
        description: String?,
        lifeDomainId: String?,
    ) -> Unit,
    onRecordHabitProgress: (habitId: String, recordedValue: Double) -> Unit,
    onUpdateHabitTarget: (
        habitId: String,
        newTargetValue: Double,
        frequency: HabitFrequency,
        unit: String?,
    ) -> Unit,
    onArchiveHabit: (String) -> Unit,
    onCreateTask: (
        title: String,
        priority: TaskPriority,
        deadlineDate: String?,
        description: String?,
        recurrencePattern: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
    ) -> Unit,
    onUpdateTaskStatus: (taskId: String, status: TaskStatus) -> Unit,
    onScheduleTimeBlockForTask: (
        taskId: String,
        blockTitle: String,
        date: String,
        startHm: String,
        endHm: String,
        note: String?,
        lifeDomainId: String?,
        inheritIfUnspecified: Boolean,
    ) -> Unit,
    onScheduleTimeBlockSeriesForTask: (
        taskId: String,
        blockTitle: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
        inheritIfUnspecified: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onSelectEvaluationPreset: (EvaluationRangePreset) -> Unit = {},
    onApplyCustomEvaluationRange: (String, String) -> Unit = { _, _ -> },
    onArchiveTask: (String) -> Unit,
    onCreateGoal: (title: String, description: String?, targetDate: String?, lifeDomainId: String?) -> Unit = { _, _, _, _ -> },
    onUpdateGoalStatus: (String, GoalStatus) -> Unit = { _, _ -> },
    onArchiveGoal: (String) -> Unit = {},
    onAddMilestone: (goalId: String, title: String) -> Unit = { _, _ -> },
    onToggleMilestone: (String) -> Unit = {},
    onCreateJournal: (title: String?, content: String, moodTag: String?, lifeDomainId: String?) -> Unit = { _, _, _, _ -> },
    onArchiveJournal: (String) -> Unit = {},
    onCreateReflection: (ReflectionTemplateType, String, String, String?) -> Unit = { _, _, _, _ -> },
    onArchiveReflection: (String) -> Unit = {},
    onCreateLearning: (topic: String, resource: String?, notes: String?, lifeDomainId: String?) -> Unit = { _, _, _, _ -> },
    onUpdateLearningProgress: (String, LearningStatus, Int) -> Unit = { _, _, _ -> },
    onArchiveLearning: (String) -> Unit = {},
    onCreateSkill: (name: String, level: SkillProficiencyLevel, notes: String?, lifeDomainId: String?) -> Unit = { _, _, _, _ -> },
    onUpdateSkillLevel: (String, SkillProficiencyLevel) -> Unit = { _, _ -> },
    onArchiveSkill: (String) -> Unit = {},
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchQueryChange: (String) -> Unit = {},
    onSelectTaskFilter: (TaskListFilter) -> Unit = {},
    onClearSearchAndFilters: () -> Unit = {},
    onUpdateTask: (Task) -> Unit = {},
    onUpdateGoal: (Goal) -> Unit = {},
    onUpdateJournal: (JournalEntry) -> Unit = {},
    onUpdateLearningItem: (LearningItem) -> Unit = {},
    onUpdateSkill: (SkillCompetency) -> Unit = {},
    onShowBottomBar: (Boolean) -> Unit = {},
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()

    var activeSubpage by remember { mutableStateOf(GrowthSubpage.HUB) }

    LaunchedEffect(activeSubpage) {
        onShowBottomBar(activeSubpage == GrowthSubpage.HUB)
    }
    DisposableEffect(Unit) {
        onDispose { onShowBottomBar(true) }
    }
    BackHandler(enabled = activeSubpage != GrowthSubpage.HUB) {
        activeSubpage = GrowthSubpage.HUB
    }

    var showCreateHabit by remember { mutableStateOf(false) }
    var showCreateTask by remember { mutableStateOf(false) }
    var showCreateGoal by remember { mutableStateOf(false) }
    var addMilestoneForGoalId by remember { mutableStateOf<String?>(null) }
    var detailGoalId by remember { mutableStateOf<String?>(null) }
    var showCreateJournal by remember { mutableStateOf(false) }
    var editJournalEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showCreateReflection by remember { mutableStateOf(false) }
    var showCreateLearning by remember { mutableStateOf(false) }
    var editLearningItem by remember { mutableStateOf<LearningItem?>(null) }
    var showCreateSkill by remember { mutableStateOf(false) }
    var editSkill by remember { mutableStateOf<SkillCompetency?>(null) }
    var scheduleForTask by remember { mutableStateOf<TaskWithTimeBlocks?>(null) }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var selectedHabitId by remember { mutableStateOf<String?>(null) }
    var editTargetHabit by remember { mutableStateOf<HabitItemUi?>(null) }
    var logNumericHabit by remember { mutableStateOf<HabitItemUi?>(null) }

    val domainsById = remember(state.lifeDomains) { state.lifeDomains.associateBy { it.id } }

    when (activeSubpage) {
        GrowthSubpage.HUB -> {
            val habitsDone = state.habits.count { it.todayLog?.isCompleted == true }
            val habitsTotal = state.habits.size
            val openTasks = state.tasks.filter { it.task.status != TaskStatus.COMPLETED }
            val highPriToday = openTasks.count { it.task.priority == TaskPriority.HIGH }
            val activeGoals = state.goals.filter { it.goal.status != GoalStatus.ARCHIVED }
            val goalPctAvg = if (activeGoals.isNotEmpty()) {
                (activeGoals.map { it.progressFraction * 100f }.average()).roundToInt()
            } else {
                0
            }
            val habitPctAvg = if (habitsTotal > 0) ((habitsDone * 100f) / habitsTotal).roundToInt() else 0
            val momentumAvg = when {
                habitsTotal > 0 && activeGoals.isNotEmpty() -> (habitPctAvg + goalPctAvg) / 2
                habitsTotal > 0 -> habitPctAvg
                activeGoals.isNotEmpty() -> goalPctAvg
                else -> 0
            }

            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .background(colors.pageBackgroundBrush),
                contentPadding = PaddingValues(bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = spacing.pageHorizontalPadding, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "PERSONAL GROWTH HUB",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                        )
                        Text(
                            text = stringResource(R.string.nav_growth),
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }

                state.errorMessage?.let { error ->
                    item {
                        FeedbackBanner(
                            message = error,
                            tone = FeedbackTone.ERROR,
                            onDismiss = onClearMessages,
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                        )
                    }
                }

                state.statusMessage?.let { status ->
                    item {
                        FeedbackBanner(
                            message = status,
                            tone = FeedbackTone.SUCCESS,
                            onDismiss = onClearMessages,
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                        )
                    }
                }

                if (state.isLoading) {
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(spacing.space12),
                        ) {
                            SkeletonLoadingCard()
                            SkeletonLoadingCard()
                        }
                    }
                } else {
                    item {
                        Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                            GrowthMomentumHeroCard(
                                momentumPercent = momentumAvg,
                                habitsTodayLabel = "$habitsDone/$habitsTotal",
                                openTasksLabel = "${openTasks.size} Open",
                                activeGoalsLabel = "${activeGoals.size} Active",
                            )
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "DAILY EXECUTION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                            )
                            SoftMinimalCard {
                                GrowthHubNavRow(
                                    code = "HB",
                                    tone = ActivityCardTone.MINT,
                                    title = "Daily Habits",
                                    subtitle = if (state.habits.isEmpty()) {
                                        "Create daily or weekly habits"
                                    } else {
                                        state.habits.take(3).joinToString(", ") { it.habit.name }
                                    },
                                    badgeText = "$habitsDone/$habitsTotal today",
                                    onClick = {
                                        onSelectSection(GrowthSection.HABITS)
                                        activeSubpage = GrowthSubpage.HABITS
                                    },
                                )
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.55f))
                                GrowthHubNavRow(
                                    code = "TK",
                                    tone = ActivityCardTone.AMBER,
                                    title = "Tasks & Priorities",
                                    subtitle = "${openTasks.size} open · $highPriToday high priority",
                                    badgeText = "${openTasks.size} open",
                                    onClick = {
                                        onSelectSection(GrowthSection.TASKS)
                                        activeSubpage = GrowthSubpage.TASKS
                                    },
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "GOALS & DIRECTION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                            )
                            SoftMinimalCard {
                                GrowthHubNavRow(
                                    code = "GL",
                                    tone = ActivityCardTone.BLUE,
                                    title = "Goals & Milestones",
                                    subtitle = if (activeGoals.isEmpty()) {
                                        "Set meaningful goals & calm milestones"
                                    } else {
                                        activeGoals.take(2).joinToString(" · ") {
                                            "${it.goal.title.take(18)} (${(it.progressFraction * 100f).roundToInt()}%)"
                                        }
                                    },
                                    badgeText = "${activeGoals.size} active",
                                    onClick = {
                                        onSelectSection(GrowthSection.GOALS)
                                        activeSubpage = GrowthSubpage.GOALS
                                    },
                                )
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.55f))
                                val evalMins = state.missionEvaluation?.totalActualMinutes ?: 0L
                                GrowthHubNavRow(
                                    code = "EV",
                                    tone = ActivityCardTone.MINT,
                                    title = "Mission Evaluation",
                                    subtitle = "Actual time & alignment across Life Domains",
                                    badgeText = "${evalMins}m logged",
                                    onClick = { activeSubpage = GrowthSubpage.MISSION_EVALUATION },
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "MIND & MASTERY",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                            )
                            SoftMinimalCard {
                                val mindEntriesCount = state.journalEntries.size + state.reflections.size
                                GrowthHubNavRow(
                                    code = "JR",
                                    tone = ActivityCardTone.PURPLE,
                                    title = "Journal & Reflections",
                                    subtitle = "Daily notes & guided weekly reviews",
                                    badgeText = "$mindEntriesCount entries",
                                    onClick = {
                                        onSelectSection(GrowthSection.JOURNAL)
                                        activeSubpage = GrowthSubpage.MIND_REFLECTION
                                    },
                                )
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.55f))
                                val masteryCount = state.learningItems.size + state.skills.size
                                GrowthHubNavRow(
                                    code = "LS",
                                    tone = ActivityCardTone.AMBER,
                                    title = "Learning & Skills",
                                    subtitle = "${state.learningItems.size} study topics · ${state.skills.size} tracked skills",
                                    badgeText = "$masteryCount items",
                                    onClick = {
                                        onSelectSection(GrowthSection.LEARNING)
                                        activeSubpage = GrowthSubpage.LEARNING_SKILLS
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        GrowthSubpage.HABITS -> {
            GrowthHabitsSubpage(
                habits = state.habits,
                domainsById = domainsById,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onNewHabit = { showCreateHabit = true },
                onOpenHabitDetail = { selectedHabitId = it.habit.id },
                onQuickActionHabit = { item ->
                    if (item.habit.trackingType == HabitTrackingType.BINARY) {
                        val nextVal = if (item.todayLog?.isCompleted == true) 0.0 else 1.0
                        onRecordHabitProgress(item.habit.id, nextVal)
                    } else {
                        logNumericHabit = item
                    }
                },
            )
        }

        GrowthSubpage.TASKS -> {
            GrowthTasksSubpage(
                tasks = state.tasks,
                selectedDate = state.selectedDate,
                domainsById = domainsById,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onNewTask = { showCreateTask = true },
                onOpenTaskDetail = { selectedTaskId = it.task.id },
                onToggleTaskDone = { item ->
                    val nextStatus = if (item.task.status == TaskStatus.COMPLETED) {
                        TaskStatus.NOT_STARTED
                    } else {
                        TaskStatus.COMPLETED
                    }
                    onUpdateTaskStatus(item.task.id, nextStatus)
                },
            )
        }

        GrowthSubpage.GOALS -> {
            GrowthGoalsSubpage(
                goals = state.goals,
                domainsById = domainsById,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onNewGoal = { showCreateGoal = true },
                onOpenGoalDetail = { detailGoalId = it.goal.id },
                onToggleMilestone = onToggleMilestone,
            )
        }

        GrowthSubpage.MIND_REFLECTION -> {
            GrowthMindReflectionSubpage(
                journals = state.journalEntries,
                reflections = state.reflections,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onNewJournal = { showCreateJournal = true },
                onNewReflection = { showCreateReflection = true },
                onOpenJournalDetail = { editJournalEntry = it },
                onArchiveReflection = onArchiveReflection,
            )
        }

        GrowthSubpage.LEARNING_SKILLS -> {
            GrowthLearningSkillsSubpage(
                learningItems = state.learningItems,
                skills = state.skills,
                domainsById = domainsById,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onNewLearning = { showCreateLearning = true },
                onNewSkill = { showCreateSkill = true },
                onOpenLearningDetail = { editLearningItem = it },
                onOpenSkillDetail = { editSkill = it },
            )
        }

        GrowthSubpage.MISSION_EVALUATION -> {
            GrowthMissionEvaluationSubpage(
                preset = state.evaluationRangePreset,
                summary = state.missionEvaluation,
                onBack = { activeSubpage = GrowthSubpage.HUB },
                onSelectPreset = onSelectEvaluationPreset,
                onApplyCustomRange = onApplyCustomEvaluationRange,
            )
        }
    }

    if (showCreateHabit) {
        HabitCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateHabit = false },
            onConfirm = { name, type, freq, target, unit, domainId ->
                onCreateHabit(name, type, freq, target, unit, null, domainId)
                showCreateHabit = false
            },
        )
    }

    selectedHabitId?.let { id ->
        val habitItem = state.habits.find { it.habit.id == id }
        if (habitItem != null) {
            HabitDetailAndHistoryDialog(
                item = habitItem,
                onDismiss = { selectedHabitId = null },
                onCheckIn = {
                    if (habitItem.habit.trackingType == HabitTrackingType.BINARY) {
                        val nextVal = if (habitItem.todayLog?.isCompleted == true) 0.0 else 1.0
                        onRecordHabitProgress(habitItem.habit.id, nextVal)
                    } else {
                        logNumericHabit = habitItem
                    }
                },
                onEditTarget = { editTargetHabit = habitItem },
                onArchive = {
                    onArchiveHabit(habitItem.habit.id)
                    selectedHabitId = null
                },
            )
        }
    }

    logNumericHabit?.let { habitItem ->
        LogMeasurementDialog(
            item = habitItem,
            onDismiss = { logNumericHabit = null },
            onConfirm = { value ->
                onRecordHabitProgress(habitItem.habit.id, value)
                logNumericHabit = null
            },
        )
    }

    editTargetHabit?.let { habitItem ->
        UpdateHabitTargetDialog(
            item = habitItem,
            onDismiss = { editTargetHabit = null },
            onConfirm = { newTarget ->
                onUpdateHabitTarget(
                    habitItem.habit.id,
                    newTarget,
                    habitItem.habit.frequency,
                    habitItem.habit.unit,
                )
                editTargetHabit = null
            },
        )
    }

    if (showCreateTask) {
        TaskFormDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateTask = false },
            onConfirm = { title, priority, deadline, desc, recurrence, recurrenceDays, domainId ->
                onCreateTask(title, priority, deadline, desc, recurrence, recurrenceDays, domainId)
                showCreateTask = false
            },
        )
    }

    selectedTaskId?.let { id ->
        val taskWithBlocks = state.tasks.find { it.task.id == id }
        if (taskWithBlocks != null) {
            TaskDetailAndEditDialog(
                item = taskWithBlocks,
                domains = state.lifeDomains,
                onDismiss = { selectedTaskId = null },
                onUpdateStatus = { status -> onUpdateTaskStatus(taskWithBlocks.task.id, status) },
                onSaveEdit = { updated -> onUpdateTask(updated) },
                onScheduleBlock = {
                    selectedTaskId = null
                    scheduleForTask = taskWithBlocks
                },
                onArchive = {
                    onArchiveTask(taskWithBlocks.task.id)
                    selectedTaskId = null
                },
            )
        }
    }

    scheduleForTask?.let { taskWithBlocks ->
        AddScheduleFullScreenSheet(
            defaultDate = state.selectedDate,
            initialMode = AddScheduleMode.FOCUS_BLOCK,
            initialTask = taskWithBlocks.task,
            availableTasks = state.tasks.map { it.task },
            availableDomains = state.lifeDomains,
            onDismiss = { scheduleForTask = null },
            onCreateTimeBlock = { title, date, startHm, endHm, taskId, note, recurrence, recurrenceDays, lifeDomainId, inheritIfUnspecified ->
                onScheduleTimeBlockSeriesForTask(
                    taskId ?: taskWithBlocks.task.id,
                    title,
                    date,
                    startHm,
                    endHm,
                    note,
                    recurrence,
                    recurrenceDays,
                    lifeDomainId,
                    inheritIfUnspecified,
                )
                scheduleForTask = null
            },
        )
    }

    if (showCreateGoal) {
        GoalCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateGoal = false },
            onConfirm = { title, description, targetDate, domainId ->
                onCreateGoal(title, description, targetDate, domainId)
                showCreateGoal = false
            },
        )
    }

    detailGoalId?.let { gid ->
        val goalWithMilestones = state.goals.find { it.goal.id == gid }
        if (goalWithMilestones != null) {
            GoalDetailDialog(
                item = goalWithMilestones,
                domains = state.lifeDomains,
                onDismiss = { detailGoalId = null },
                onEditGoal = { updated -> onUpdateGoal(updated) },
                onUpdateStatus = { status -> onUpdateGoalStatus(goalWithMilestones.goal.id, status) },
                onAddMilestone = { addMilestoneForGoalId = goalWithMilestones.goal.id },
                onToggleMilestone = onToggleMilestone,
                onArchiveGoal = {
                    onArchiveGoal(goalWithMilestones.goal.id)
                    detailGoalId = null
                },
            )
        }
    }

    addMilestoneForGoalId?.let { gid ->
        val goalItem = state.goals.find { it.goal.id == gid }
        if (goalItem != null) {
            MilestoneCreateDialog(
                goalTitle = goalItem.goal.title,
                onDismiss = { addMilestoneForGoalId = null },
                onConfirm = { title ->
                    onAddMilestone(goalItem.goal.id, title)
                    addMilestoneForGoalId = null
                },
            )
        }
    }

    if (showCreateJournal || editJournalEntry != null) {
        val currentEntry = editJournalEntry
        JournalCreateDialog(
            domains = state.lifeDomains,
            initialEntry = currentEntry,
            selectedDate = currentEntry?.date ?: state.selectedDate,
            onDismiss = {
                showCreateJournal = false
                editJournalEntry = null
            },
            onConfirm = { title, content, mood, domainId ->
                if (currentEntry != null) {
                    onUpdateJournal(
                        currentEntry.copy(
                            title = title,
                            content = content,
                            moodTag = mood,
                            lifeDomainId = domainId,
                        ),
                    )
                } else {
                    onCreateJournal(title, content, mood, domainId)
                }
                showCreateJournal = false
                editJournalEntry = null
            },
        )
    }

    if (showCreateReflection) {
        ReflectionCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateReflection = false },
            onConfirm = { type, title, response, domainId ->
                onCreateReflection(type, title, response, domainId)
                showCreateReflection = false
            },
        )
    }

    if (showCreateLearning) {
        LearningCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateLearning = false },
            onConfirm = { topic, resource, notes, domainId ->
                onCreateLearning(topic, resource, notes, domainId)
                showCreateLearning = false
            },
        )
    }

    editLearningItem?.let { item ->
        LearningUpdateDialog(
            item = item,
            domains = state.lifeDomains,
            onDismiss = { editLearningItem = null },
            onConfirm = { updated ->
                onUpdateLearningItem(updated)
                editLearningItem = null
            },
            onArchive = {
                onArchiveLearning(item.id)
                editLearningItem = null
            },
        )
    }

    if (showCreateSkill) {
        SkillCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateSkill = false },
            onConfirm = { name, level, notes, domainId ->
                onCreateSkill(name, level, notes, domainId)
                showCreateSkill = false
            },
        )
    }

    editSkill?.let { skill ->
        SkillLevelDialog(
            skill = skill,
            domains = state.lifeDomains,
            onDismiss = { editSkill = null },
            onConfirm = { updated ->
                onUpdateSkill(updated)
                editSkill = null
            },
            onArchive = {
                onArchiveSkill(skill.id)
                editSkill = null
            },
        )
    }
}

@Composable
private fun HabitDetailAndHistoryDialog(
    item: HabitItemUi,
    onDismiss: () -> Unit,
    onCheckIn: () -> Unit,
    onEditTarget: () -> Unit,
    onArchive: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    val target = item.effectiveTarget
    var showArchiveConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GradientModalSurface(
            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.space24),
                verticalArrangement = Arrangement.spacedBy(spacing.space16),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "←", onClick = onDismiss)
                    Text("Habit Detail & History", style = typography.h3, color = colors.textPrimary)
                    Box(modifier = Modifier.size(40.dp))
                }

                SoftMinimalCard {
                    Text(item.habit.name, style = typography.h3, color = colors.textPrimary)
                    val targetDesc = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                        "${item.habit.frequency.name} · Binary"
                    } else {
                        "${item.habit.trackingType.name} · ${item.habit.frequency.name} · Current Target: ${target?.targetValue ?: 0.0} ${item.habit.unit.orEmpty()}".trim()
                    }
                    Text(targetDesc, style = typography.body, color = colors.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        SoftAccentButton(
                            text = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                                if (item.todayLog?.isCompleted == true) "✓ Completed" else "Mark Done"
                            } else {
                                "Update Target"
                            },
                            onClick = {
                                if (item.habit.trackingType == HabitTrackingType.BINARY) {
                                    onCheckIn()
                                } else {
                                    onEditTarget()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            size = SoftButtonSize.COMPACT,
                        )
                        if (item.habit.trackingType != HabitTrackingType.BINARY) {
                            SoftSecondaryButton(
                                text = "Check In",
                                onClick = onCheckIn,
                                modifier = Modifier.weight(1f),
                                size = SoftButtonSize.COMPACT,
                            )
                        }
                        SoftToneButton(
                            text = "Archive",
                            containerColor = colors.categoryNotes,
                            onClick = { showArchiveConfirm = true },
                            modifier = Modifier.weight(1f),
                            size = SoftButtonSize.COMPACT,
                        )
                    }
                }

                SoftMinimalCard {
                    Text(
                        text = "Target History (Immutable Snapshots)",
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    if (item.targetHistory.isEmpty()) {
                        Text(
                            text = "No target snapshots recorded.",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    } else {
                        item.targetHistory.forEach { snapshot ->
                            Text(
                                text = "• ${snapshot.targetValue} ${snapshot.unit.orEmpty()} (${snapshot.frequency.name}) · Effective ${snapshot.effectiveFrom}".trim(),
                                style = typography.caption,
                                color = colors.textPrimary,
                            )
                        }
                    }
                    Text(
                        text = "Past logs keep the target active on their date.",
                        style = typography.caption,
                        color = colors.primary,
                    )
                }

                SoftMinimalCard {
                    Text(
                        text = "Recent Logs (No Punitive Streaks)",
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    if (item.recentLogs.isEmpty()) {
                        Text(
                            text = "No logs in the last 14 days. Check in at your own pace.",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    } else {
                        item.recentLogs.forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${UiDateTimeFormatter.formatFriendlyDate(log.date)} · ${log.recordedValue} ${item.habit.unit.orEmpty()}".trim(),
                                    style = typography.caption,
                                    color = colors.textPrimary,
                                )
                                if (log.isCompleted) {
                                    StatusBadge(text = "Met", backgroundColor = colors.categoryWellbeing)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showArchiveConfirm) {
        SoftConfirmationDialog(
            title = "Archive Habit?",
            message = "Hidden from active check-ins. Historical logs and target snapshots remain preserved.",
            confirmLabel = "Archive Habit",
            confirmContainerColor = colors.categoryPersonal,
            onConfirm = {
                showArchiveConfirm = false
                onArchive()
            },
            onDismiss = { showArchiveConfirm = false },
        )
    }
}

@Composable
fun HabitCreateDialog(
    domains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String?,
        lifeDomainId: String?,
    ) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var name by remember { mutableStateOf("") }
    var trackingType by remember { mutableStateOf(HabitTrackingType.BINARY) }
    var frequency by remember { mutableStateOf(HabitFrequency.DAILY) }
    var targetText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        GradientModalSurface(
            modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(spacing.space24),
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text("New Habit", style = typography.h3, color = colors.textPrimary)
                    Box(modifier = Modifier.size(40.dp))
                }
                SoftOutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Habit Name",
                )
                SegmentedPillRow(
                    options = listOf(
                        HabitTrackingType.BINARY to "Binary",
                        HabitTrackingType.QUANTITY to "Qty",
                        HabitTrackingType.DURATION to "Time",
                    ),
                    selected = trackingType,
                    onSelect = {
                        trackingType = it
                        if (it == HabitTrackingType.BINARY) targetText = "1"
                        if (it == HabitTrackingType.DURATION && unit.isBlank()) unit = "min"
                    },
                )
                SegmentedPillRow(
                    options = listOf(
                        HabitFrequency.DAILY to "Daily",
                        HabitFrequency.WEEKLY to "Weekly",
                    ),
                    selected = frequency,
                    onSelect = { frequency = it },
                )
                val targetVal = targetText.trim().toDoubleOrNull() ?: 0.0
                if (trackingType != HabitTrackingType.BINARY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                        SoftOutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = "Target",
                            modifier = Modifier.weight(1f),
                            errorText = if (targetVal <= 0.0) "Positive number required" else null,
                        )
                        SoftOutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = "Unit",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                com.personalos.ui.components.MissionDomainChipSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = name.isNotBlank() && (trackingType == HabitTrackingType.BINARY || targetVal > 0.0),
                        onClick = {
                            onConfirm(
                                name.trim(),
                                trackingType,
                                frequency,
                                targetVal,
                                unit.trim().ifBlank { null },
                                selectedDomainId,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LogMeasurementDialog(
    item: HabitItemUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    var valueText by remember { mutableStateOf((item.todayLog?.recordedValue ?: 0.0).toString()) }
    val parsed = valueText.trim().toDoubleOrNull()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = PersonalOSTheme.shapes.largeCard,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(spacing.space24),
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Text("Log ${item.habit.name}", style = typography.h4, color = colors.textPrimary)
                item.effectiveTarget?.let { target ->
                    Text(
                        text = "Target: ${target.targetValue} ${item.habit.unit ?: "units"}",
                        style = typography.caption,
                        color = colors.textSecondary,
                    )
                }
                SoftOutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = "Value (${item.habit.unit ?: "units"})",
                    errorText = if (parsed == null || parsed < 0.0) "Enter a valid non-negative number" else null,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftAccentButton(
                        text = "Save Log",
                        enabled = parsed != null && parsed >= 0.0,
                        onClick = { if (parsed != null) onConfirm(parsed) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowthMomentumHeroCard(
    momentumPercent: Int,
    habitsTodayLabel: String,
    openTasksLabel: String,
    activeGoalsLabel: String,
) {
    val colors = PersonalOSTheme.colors
    val tileBg = if (colors.isNight) Color(0xFF182735) else Color(0xFF215A8C)
    val subColor = if (colors.isNight) colors.textSecondary else Color.White.copy(alpha = 0.85f)
    val mainText = Color.White

    GradientHeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "ACTIVE MOMENTUM",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = subColor,
                )
                Text(
                    text = "Steady Weekly Progress",
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = mainText,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(tileBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "$momentumPercent% Avg",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = mainText,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple(habitsTodayLabel, "Habits Today", Color(0xFFA9DCC8)),
                Triple(openTasksLabel, "Priority Tasks", mainText),
                Triple(activeGoalsLabel, "Life Goals", mainText),
            ).forEach { (value, label, valueColor) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = tileBg,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = value,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            maxLines = 1,
                        )
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowthHubNavRow(
    code: String,
    tone: ActivityCardTone,
    title: String,
    subtitle: String,
    badgeText: String,
    onClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val toneColors = activityToneColorsFor(tone)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(toneColors.tileBackground),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = code,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = toneColors.primaryText,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(toneColors.tileBackground)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = badgeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = toneColors.primaryText,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_profile_chevron_right),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun UpdateHabitTargetDialog(
    item: HabitItemUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    var targetText by remember { mutableStateOf((item.effectiveTarget?.targetValue ?: 1.0).toString()) }
    val parsed = targetText.trim().toDoubleOrNull()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = PersonalOSTheme.shapes.largeCard,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(spacing.space24),
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Text("Update Future Target", style = typography.h4, color = colors.textPrimary)
                Text(
                    text = "Past habit logs preserve their original target configuration.",
                    style = typography.caption,
                    color = colors.textSecondary,
                )
                SoftOutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = "New Target (${item.habit.unit ?: "units"})",
                    errorText = if (parsed == null || parsed <= 0.0) "Enter a positive target" else null,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Update",
                        enabled = parsed != null && parsed > 0.0,
                        onClick = { if (parsed != null) onConfirm(parsed) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
