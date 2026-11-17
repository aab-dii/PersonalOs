package com.personalos.ui.growth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.SectionHeader
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.UiDateTimeFormatter
import java.time.ZoneId

@Composable
fun GrowthRoute(
    modifier: Modifier = Modifier,
    viewModel: GrowthViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GrowthScreen(
        state = state,
        onSelectSection = viewModel::selectSection,
        onCreateHabit = viewModel::createHabit,
        onRecordHabitProgress = viewModel::recordHabitProgress,
        onUpdateHabitTarget = viewModel::updateHabitTarget,
        onArchiveHabit = viewModel::archiveHabit,
        onCreateTask = viewModel::createTask,
        onUpdateTaskStatus = viewModel::updateTaskStatus,
        onScheduleTimeBlockForTask = { taskId, title, date, startHm, endHm ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, ZoneId.systemDefault().id)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, ZoneId.systemDefault().id)
            if (start != null && end != null && end > start) {
                viewModel.scheduleTimeBlockForTask(taskId, title, date, start, end)
            }
        },
        onArchiveTask = viewModel::archiveTask,
        onCreateGoal = viewModel::createGoal,
        onUpdateGoalStatus = viewModel::updateGoalStatus,
        onArchiveGoal = viewModel::archiveGoal,
        onAddMilestone = { goalId, title -> viewModel.addMilestone(goalId, title) },
        onToggleMilestone = viewModel::toggleMilestone,
        onCreateJournal = { title, content, mood, domainId ->
            viewModel.createJournalEntry(title, content, mood, domainId)
        },
        onArchiveJournal = viewModel::archiveJournalEntry,
        onCreateReflection = { type, title, response, domainId ->
            viewModel.createReflection(type, title, response, domainId)
        },
        onArchiveReflection = viewModel::archiveReflection,
        onCreateLearning = { topic, resource, notes, domainId ->
            viewModel.createLearningItem(topic, resource, notes, lifeDomainId = domainId)
        },
        onUpdateLearningProgress = viewModel::updateLearningProgress,
        onArchiveLearning = viewModel::archiveLearningItem,
        onCreateSkill = { name, level, notes, domainId ->
            viewModel.createSkill(name, level, notes, lifeDomainId = domainId)
        },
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
    ) -> Unit,
    onUpdateTaskStatus: (taskId: String, status: TaskStatus) -> Unit,
    onScheduleTimeBlockForTask: (
        taskId: String,
        blockTitle: String,
        date: String,
        startHm: String,
        endHm: String,
    ) -> Unit,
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
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    var showCreateHabit by remember { mutableStateOf(false) }
    var showCreateTask by remember { mutableStateOf(false) }
    var showCreateGoal by remember { mutableStateOf(false) }
    var addMilestoneForGoal by remember { mutableStateOf<GoalWithMilestones?>(null) }
    var showCreateJournal by remember { mutableStateOf(false) }
    var showCreateReflection by remember { mutableStateOf(false) }
    var showCreateLearning by remember { mutableStateOf(false) }
    var editLearningItem by remember { mutableStateOf<LearningItem?>(null) }
    var showCreateSkill by remember { mutableStateOf(false) }
    var editSkill by remember { mutableStateOf<SkillCompetency?>(null) }
    var scheduleForTask by remember { mutableStateOf<TaskWithTimeBlocks?>(null) }
    var editTargetHabit by remember { mutableStateOf<HabitItemUi?>(null) }
    var logNumericHabit by remember { mutableStateOf<HabitItemUi?>(null) }
    val domainsById = remember(state.lifeDomains) { state.lifeDomains.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = spacing.pageHorizontalPadding,
            end = spacing.pageHorizontalPadding,
            top = spacing.space24,
            bottom = 112.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.space16),
    ) {
        item {
            SectionHeader(
                overline = stringResource(R.string.growth_placeholder_subtitle),
                title = stringResource(R.string.nav_growth),
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                SegmentedPillRow(
                    options = listOf(
                        GrowthSection.HABITS to "Habits",
                        GrowthSection.TASKS to "Tasks",
                        GrowthSection.GOALS to "Goals",
                    ),
                    selected = state.selectedSection,
                    onSelect = onSelectSection,
                )
                SegmentedPillRow(
                    options = listOf(
                        GrowthSection.JOURNAL to "Journal",
                        GrowthSection.REFLECTION to "Reflection",
                        GrowthSection.LEARNING to "Learning",
                        GrowthSection.SKILLS to "Skills",
                    ),
                    selected = state.selectedSection,
                    onSelect = onSelectSection,
                )
            }
        }

        state.errorMessage?.let { error ->
            item {
                SoftMinimalCard(containerColor = colors.categoryNotes) {
                    Text(text = error, style = typography.body, color = colors.textPrimary)
                    SoftSecondaryButton(text = "Dismiss", onClick = onClearMessages)
                }
            }
        }

        state.statusMessage?.let { status ->
            item {
                SoftMinimalCard(containerColor = colors.categoryWellbeing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = status,
                            style = typography.body,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onClearMessages) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.space24),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.primary)
                }
            }
        } else {
            when (state.selectedSection) {
                GrowthSection.HABITS -> {
                    item {
                        SoftPrimaryButton(
                            text = "+ New Habit",
                            onClick = { showCreateHabit = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.habits.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = "No active habits yet",
                                message = "Create binary, quantity, or duration habits without streak pressure.",
                            )
                        }
                    } else {
                        items(state.habits, key = { it.habit.id }) { item ->
                            HabitCard(
                                item = item,
                                onCheckIn = {
                                    if (item.habit.trackingType == HabitTrackingType.BINARY) {
                                        val nextVal = if (item.todayLog?.isCompleted == true) 0.0 else 1.0
                                        onRecordHabitProgress(item.habit.id, nextVal)
                                    } else {
                                        logNumericHabit = item
                                    }
                                },
                                onEditTarget = { editTargetHabit = item },
                                onArchive = { onArchiveHabit(item.habit.id) },
                            )
                        }
                    }
                }
                GrowthSection.TASKS -> {
                    item {
                        SoftPrimaryButton(
                            text = "+ New Task",
                            onClick = { showCreateTask = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.tasks.isEmpty()) {
                        item {
                            EmptySectionCard(
                                title = "No active tasks",
                                message = "Capture tasks lightly and plan them in one or more TimeBlocks when ready.",
                            )
                        }
                    } else {
                        items(state.tasks, key = { it.task.id }) { taskWithBlocks ->
                            TaskCard(
                                item = taskWithBlocks,
                                onUpdateStatus = { status -> onUpdateTaskStatus(taskWithBlocks.task.id, status) },
                                onScheduleBlock = { scheduleForTask = taskWithBlocks },
                                onArchive = { onArchiveTask(taskWithBlocks.task.id) },
                            )
                        }
                    }
                }
                GrowthSection.GOALS -> {
                    goalsSectionItems(
                        goals = state.goals,
                        domainsById = domainsById,
                        onNewGoal = { showCreateGoal = true },
                        onAddMilestone = { addMilestoneForGoal = it },
                        onToggleMilestone = onToggleMilestone,
                        onUpdateGoalStatus = onUpdateGoalStatus,
                        onArchiveGoal = onArchiveGoal,
                    )
                }
                GrowthSection.JOURNAL -> {
                    journalSectionItems(
                        entries = state.journalEntries,
                        domainsById = domainsById,
                        onNewEntry = { showCreateJournal = true },
                        onArchiveEntry = onArchiveJournal,
                    )
                }
                GrowthSection.REFLECTION -> {
                    reflectionSectionItems(
                        reflections = state.reflections,
                        domainsById = domainsById,
                        onNewReflection = { showCreateReflection = true },
                        onArchiveReflection = onArchiveReflection,
                    )
                }
                GrowthSection.LEARNING -> {
                    learningSectionItems(
                        items = state.learningItems,
                        domainsById = domainsById,
                        onNewLearning = { showCreateLearning = true },
                        onUpdateItem = { editLearningItem = it },
                        onArchiveItem = onArchiveLearning,
                    )
                }
                GrowthSection.SKILLS -> {
                    skillsSectionItems(
                        skills = state.skills,
                        domainsById = domainsById,
                        onNewSkill = { showCreateSkill = true },
                        onEditLevel = { editSkill = it },
                        onArchiveSkill = onArchiveSkill,
                    )
                }
            }
        }
    }

    if (showCreateHabit) {
        HabitCreateDialog(
            onDismiss = { showCreateHabit = false },
            onConfirm = { name, type, freq, target, unit ->
                onCreateHabit(name, type, freq, target, unit, null)
                showCreateHabit = false
            },
        )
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
        TaskCreateDialog(
            onDismiss = { showCreateTask = false },
            onConfirm = { title, priority, deadline ->
                onCreateTask(title, priority, deadline, null)
                showCreateTask = false
            },
        )
    }

    scheduleForTask?.let { taskWithBlocks ->
        ScheduleTaskBlockDialog(
            taskWithBlocks = taskWithBlocks,
            defaultDate = state.selectedDate,
            onDismiss = { scheduleForTask = null },
            onConfirm = { title, date, startHm, endHm ->
                onScheduleTimeBlockForTask(taskWithBlocks.task.id, title, date, startHm, endHm)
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

    addMilestoneForGoal?.let { goalItem ->
        MilestoneCreateDialog(
            goalTitle = goalItem.goal.title,
            onDismiss = { addMilestoneForGoal = null },
            onConfirm = { title ->
                onAddMilestone(goalItem.goal.id, title)
                addMilestoneForGoal = null
            },
        )
    }

    if (showCreateJournal) {
        JournalCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showCreateJournal = false },
            onConfirm = { title, content, mood, domainId ->
                onCreateJournal(title, content, mood, domainId)
                showCreateJournal = false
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
            onDismiss = { editLearningItem = null },
            onConfirm = { status, progress ->
                onUpdateLearningProgress(item.id, status, progress)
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
            onDismiss = { editSkill = null },
            onConfirm = { level ->
                onUpdateSkillLevel(skill.id, level)
                editSkill = null
            },
        )
    }
}

@Composable
private fun HabitCard(
    item: HabitItemUi,
    onCheckIn: () -> Unit,
    onEditTarget: () -> Unit,
    onArchive: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val target = item.effectiveTarget
    val recorded = item.todayLog?.recordedValue ?: 0.0
    val isDone = item.todayLog?.isCompleted == true

    SoftMinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space4),
            ) {
                Text(
                    text = item.habit.name,
                    style = PersonalOSTheme.typography.h4,
                    color = colors.textPrimary,
                )
                val targetLabel = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                    "${item.habit.frequency.name} · Binary"
                } else {
                    val unitSuffix = item.habit.unit?.let { " $it" }.orEmpty()
                    "$recorded / ${target?.targetValue ?: 0.0}$unitSuffix (${item.habit.frequency.name})"
                }
                Text(
                    text = targetLabel,
                    style = PersonalOSTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            StatusBadge(
                text = if (isDone) "Done" else "Pending",
                backgroundColor = if (isDone) colors.categoryWellbeing else colors.elevatedSurface,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            SoftPrimaryButton(
                text = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                    if (isDone) "Undo" else "Complete"
                } else {
                    "Log Progress"
                },
                onClick = onCheckIn,
            )
            if (item.habit.trackingType != HabitTrackingType.BINARY) {
                SoftSecondaryButton(text = "Edit Target", onClick = onEditTarget)
            }
            SoftSecondaryButton(text = "Archive", onClick = onArchive)
        }
    }
}

@Composable
private fun TaskCard(
    item: TaskWithTimeBlocks,
    onUpdateStatus: (TaskStatus) -> Unit,
    onScheduleBlock: () -> Unit,
    onArchive: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val task = item.task

    SoftMinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.space4),
            ) {
                Text(
                    text = task.title,
                    style = PersonalOSTheme.typography.h4,
                    color = colors.textPrimary,
                )
                val meta = buildString {
                    append("${task.priority.name} priority")
                    task.deadlineDate?.let { append(" · Due $it") }
                    append(" · ${item.timeBlocks.size} block(s)")
                }
                Text(
                    text = meta,
                    style = PersonalOSTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            StatusBadge(
                text = task.status.name,
                backgroundColor = when (task.status) {
                    TaskStatus.COMPLETED -> colors.categoryWellbeing
                    TaskStatus.IN_PROGRESS -> colors.categoryLearning
                    TaskStatus.CANCELLED -> colors.categoryNotes
                    TaskStatus.NOT_STARTED -> colors.elevatedSurface
                },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            if (task.status != TaskStatus.COMPLETED) {
                SoftPrimaryButton(
                    text = if (task.status == TaskStatus.NOT_STARTED) "Start" else "Complete",
                    onClick = {
                        val next = if (task.status == TaskStatus.NOT_STARTED) {
                            TaskStatus.IN_PROGRESS
                        } else {
                            TaskStatus.COMPLETED
                        }
                        onUpdateStatus(next)
                    },
                )
                SoftSecondaryButton(text = "+ Block", onClick = onScheduleBlock)
            }
            SoftSecondaryButton(text = "Archive", onClick = onArchive)
        }
    }
}

@Composable
private fun HabitCreateDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        trackingType: HabitTrackingType,
        frequency: HabitFrequency,
        targetValue: Double,
        unit: String?,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var trackingType by remember { mutableStateOf(HabitTrackingType.BINARY) }
    var frequency by remember { mutableStateOf(HabitFrequency.DAILY) }
    var targetText by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Habit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Habit Name") },
                    singleLine = true,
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
                if (trackingType != HabitTrackingType.BINARY) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { targetText = it },
                            label = { Text("Target") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                    }
                }
            }
        },
        confirmButton = {
            val targetVal = targetText.trim().toDoubleOrNull() ?: 0.0
            TextButton(
                onClick = { onConfirm(name, trackingType, frequency, targetVal, unit.ifBlank { null }) },
                enabled = name.isNotBlank() && (trackingType == HabitTrackingType.BINARY || targetVal > 0.0),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun LogMeasurementDialog(
    item: HabitItemUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var valueText by remember { mutableStateOf((item.todayLog?.recordedValue ?: 0.0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${item.habit.name}") },
        text = {
            OutlinedTextField(
                value = valueText,
                onValueChange = { valueText = it },
                label = { Text("Value (${item.habit.unit ?: "units"})") },
                singleLine = true,
            )
        },
        confirmButton = {
            val parsed = valueText.trim().toDoubleOrNull()
            TextButton(
                onClick = { if (parsed != null) onConfirm(parsed) },
                enabled = parsed != null && parsed >= 0.0,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun UpdateHabitTargetDialog(
    item: HabitItemUi,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    var targetText by remember { mutableStateOf((item.effectiveTarget?.targetValue ?: 1.0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Future Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Past habit logs preserve their original target configuration.",
                    style = PersonalOSTheme.typography.caption,
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("New Target (${item.habit.unit ?: "units"})") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            val parsed = targetText.trim().toDoubleOrNull()
            TextButton(
                onClick = { if (parsed != null) onConfirm(parsed) },
                enabled = parsed != null && parsed > 0.0,
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun TaskCreateDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, priority: TaskPriority, deadline: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var deadline by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                )
                SegmentedPillRow(
                    options = listOf(
                        TaskPriority.LOW to "Low",
                        TaskPriority.MEDIUM to "Medium",
                        TaskPriority.HIGH to "High",
                    ),
                    selected = priority,
                    onSelect = { priority = it },
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Deadline YYYY-MM-DD (optional)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, priority, deadline.ifBlank { null }) },
                enabled = title.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun ScheduleTaskBlockDialog(
    taskWithBlocks: TaskWithTimeBlocks,
    defaultDate: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, date: String, startHm: String, endHm: String) -> Unit,
) {
    var title by remember { mutableStateOf(taskWithBlocks.task.title) }
    var date by remember { mutableStateOf(defaultDate) }
    var startHm by remember { mutableStateOf("10:00") }
    var endHm by remember { mutableStateOf("11:00") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule TimeBlock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Block Title") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHm,
                        onValueChange = { startHm = it },
                        label = { Text("Start (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = endHm,
                        onValueChange = { endHm = it },
                        label = { Text("End (HH:mm)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, date, startHm, endHm) },
                enabled = title.isNotBlank(),
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
