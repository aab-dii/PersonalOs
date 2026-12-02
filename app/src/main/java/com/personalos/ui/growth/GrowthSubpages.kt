package com.personalos.ui.growth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.MissionEvaluationSummary
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.ui.components.ActivityCardTone
import com.personalos.ui.components.BottomHintBar
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.EnrichedActivityCard
import com.personalos.ui.components.EqualTabFilterBar
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftOutlinedTextField
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.SubpageTopHeader
import com.personalos.ui.components.TimeTileContent
import com.personalos.ui.components.UiDateTimeFormatter
import com.personalos.ui.components.activityToneColorsFor
import com.personalos.ui.components.v2OnPrimaryAccentColor
import com.personalos.ui.components.v2PrimaryAccentColor
import java.util.Locale
import kotlin.math.roundToInt

enum class GrowthSubpage {
    HUB,
    HABITS,
    TASKS,
    GOALS,
    MIND_REFLECTION,
    LEARNING_SKILLS,
    MISSION_EVALUATION,
}

private enum class TasksSubpageTab {
    OPEN,
    TODAY,
    COMPLETED,
}

private enum class MindReflectionTab {
    JOURNAL,
    REFLECTIONS,
}

private enum class LearningSkillsTab {
    LEARNING,
    SKILLS,
}

@Composable
internal fun GrowthHabitsSubpage(
    habits: List<HabitItemUi>,
    domainsById: Map<String, LifeDomain> = emptyMap(),
    onBack: () -> Unit,
    onNewHabit: () -> Unit,
    onOpenHabitDetail: (HabitItemUi) -> Unit,
    onQuickActionHabit: (HabitItemUi) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
    val completedCount = habits.count { it.todayLog?.isCompleted == true }
    val pct = if (habits.isNotEmpty()) ((completedCount * 100f) / habits.size).roundToInt() else 0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(start = spacing.pageHorizontalPadding, end = spacing.pageHorizontalPadding, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Daily Habits",
                onBack = onBack,
                actionLabel = "+ Habit",
                onAction = onNewHabit,
            )
        }

        item {
            val bannerBg = if (colors.isNight) Color(0xFF182D40) else Color(0xFFE6F2FA)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "TODAY'S CHECK-IN",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                        )
                        Text(
                            text = "$completedCount of ${habits.size} habits completed",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Flexible cadence · Progress over perfection",
                            fontSize = 10.5.sp,
                            color = colors.textSecondary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(mintColors.tileBackground)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "$pct%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = mintColors.primaryText,
                        )
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptySectionCard(
                    title = "No active habits yet",
                    message = "Create binary, quantity, or duration habits without streak pressure.",
                    actionLabel = "+ Habit",
                    onAction = onNewHabit,
                )
            }
        } else {
            items(habits, key = { it.habit.id }) { item ->
                val isDone = item.todayLog?.isCompleted == true
                val targetVal = (item.effectiveTarget?.targetValue ?: 1.0).coerceAtLeast(1.0)
                val recorded = item.todayLog?.recordedValue ?: 0.0
                val fraction = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                    if (isDone) 1f else 0f
                } else {
                    (recorded / targetVal).toFloat().coerceIn(0f, 1f)
                }
                val tone = if (isDone) ActivityCardTone.MINT else ActivityCardTone.AMBER
                val toneColors = activityToneColorsFor(tone)
                val initials = item.habit.name
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { "HB" }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenHabitDetail(item) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(
                        width = if (!isDone) 1.5.dp else 1.dp,
                        color = if (!isDone) primaryAccent else colors.border,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(toneColors.tileBackground),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initials,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = toneColors.primaryText,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = item.habit.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val targetText = buildString {
                                    if (item.habit.trackingType == HabitTrackingType.BINARY) {
                                        append("${item.habit.frequency.name.lowercase().replaceFirstChar { it.uppercase() }} · Binary")
                                    } else {
                                        append(
                                            "Target: ${formatNumberClean(targetVal)} ${item.habit.unit ?: "units"} / ${
                                                item.habit.frequency.name.lowercase()
                                            }",
                                        )
                                    }
                                    item.habit.lifeDomainId?.let { domainsById[it]?.name }?.let { dName ->
                                        append(" · $dName")
                                    }
                                }
                                Text(
                                    text = targetText,
                                    fontSize = 10.5.sp,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDone) mintColors.tileBackground else primaryAccent)
                                    .clickable(role = Role.Button) { onQuickActionHabit(item) }
                                    .padding(horizontal = 11.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = when {
                                        isDone -> "Done ✓"
                                        item.habit.trackingType == HabitTrackingType.BINARY -> "Mark"
                                        else -> "+ Log"
                                    },
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDone) mintColors.primaryText else v2OnPrimaryAccentColor(),
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (isDone) mintColors.primaryText else primaryAccent,
                            trackColor = colors.elevatedSurface,
                        )

                        val recentDoneDays = item.recentLogs.count { it.isCompleted }
                        val footText = if (item.habit.trackingType == HabitTrackingType.BINARY) {
                            "$recentDoneDays recent check-in(s) · Tap card for history & settings"
                        } else {
                            "${formatNumberClean(recorded)} / ${formatNumberClean(targetVal)} ${item.habit.unit ?: "units"} logged · $recentDoneDays recent days"
                        }
                        Text(
                            text = footText,
                            fontSize = 10.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        item {
            BottomHintBar("Single action per card (+ Log / Done ✓) · Tap card for history & settings")
        }
    }
}

@Composable
internal fun GrowthTasksSubpage(
    tasks: List<TaskWithTimeBlocks>,
    selectedDate: String,
    domainsById: Map<String, LifeDomain> = emptyMap(),
    onBack: () -> Unit,
    onNewTask: () -> Unit,
    onOpenTaskDetail: (TaskWithTimeBlocks) -> Unit,
    onToggleTaskDone: (TaskWithTimeBlocks) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    var activeTab by remember { mutableStateOf(TasksSubpageTab.OPEN) }

    val openTasks = remember(tasks) { tasks.filter { it.task.status != TaskStatus.COMPLETED } }
    val todayTasks = remember(openTasks, selectedDate) {
        openTasks.filter { it.task.deadlineDate == selectedDate || it.task.priority == TaskPriority.HIGH }
    }
    val completedTasks = remember(tasks) { tasks.filter { it.task.status == TaskStatus.COMPLETED } }

    val visibleList = when (activeTab) {
        TasksSubpageTab.OPEN -> openTasks
        TasksSubpageTab.TODAY -> todayTasks
        TasksSubpageTab.COMPLETED -> completedTasks
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(start = spacing.pageHorizontalPadding, end = spacing.pageHorizontalPadding, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Tasks & Priorities",
                onBack = onBack,
                actionLabel = "+ Task",
                onAction = onNewTask,
            )
        }

        item {
            EqualTabFilterBar(
                options = listOf(
                    TasksSubpageTab.OPEN to "Open (${openTasks.size})",
                    TasksSubpageTab.TODAY to "Today (${todayTasks.size})",
                    TasksSubpageTab.COMPLETED to "Completed (${completedTasks.size})",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
        }

        if (visibleList.isEmpty()) {
            item {
                EmptySectionCard(
                    title = "No tasks in this view",
                    message = "Capture tasks lightly and link them to Focus Blocks whenever helpful.",
                    actionLabel = "+ Task",
                    onAction = onNewTask,
                )
            }
        } else {
            items(visibleList, key = { it.task.id }) { item ->
                GrowthEnrichedTaskCard(
                    item = item,
                    selectedDate = selectedDate,
                    domainsById = domainsById,
                    onCardClick = { onOpenTaskDetail(item) },
                    onBadgeClick = { onToggleTaskDone(item) },
                )
            }
        }

        if (activeTab != TasksSubpageTab.COMPLETED && completedTasks.isNotEmpty()) {
            item {
                Text(
                    text = "COMPLETED TODAY",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(completedTasks.take(3), key = { "done-${it.task.id}" }) { item ->
                GrowthEnrichedTaskCard(
                    item = item,
                    selectedDate = selectedDate,
                    domainsById = domainsById,
                    onCardClick = { onOpenTaskDetail(item) },
                    onBadgeClick = { onToggleTaskDone(item) },
                )
            }
        }

        item {
            BottomHintBar("Tap badge to toggle complete · Tap task to schedule Focus Block or edit")
        }
    }
}

@Composable
private fun GrowthEnrichedTaskCard(
    item: TaskWithTimeBlocks,
    selectedDate: String,
    domainsById: Map<String, LifeDomain> = emptyMap(),
    onCardClick: () -> Unit,
    onBadgeClick: () -> Unit,
) {
    val task = item.task
    val isDone = task.status == TaskStatus.COMPLETED
    val tone = when {
        isDone -> ActivityCardTone.MINT
        task.priority == TaskPriority.HIGH -> ActivityCardTone.AMBER
        task.priority == TaskPriority.LOW -> ActivityCardTone.MINT
        else -> ActivityCardTone.BLUE
    }
    val duePrimary = when {
        isDone -> "DONE"
        task.deadlineDate == selectedDate -> "TODAY"
        task.deadlineDate != null -> UiDateTimeFormatter.shortMonthDay(task.deadlineDate).uppercase(Locale.ENGLISH)
        else -> task.priority.name.take(4)
    }
    val dueSecondary = when {
        item.timeBlocks.isNotEmpty() -> UiDateTimeFormatter.formatEpochToHourMinute(
            item.timeBlocks.first().startAt,
            item.timeBlocks.first().zoneId,
        )
        task.status == TaskStatus.IN_PROGRESS -> "Active"
        else -> task.priority.name.lowercase().replaceFirstChar { it.uppercase() }
    }
    val badgeText = when {
        isDone -> "Done ✓"
        task.priority == TaskPriority.HIGH -> "High"
        task.priority == TaskPriority.MEDIUM -> "Med"
        else -> "Low"
    }
    EnrichedActivityCard(
        timeTile = TimeTileContent.DueDate(duePrimary, dueSecondary),
        tone = tone,
        title = task.title,
        subtitle = task.description?.ifBlank { null }
            ?: "${item.timeBlocks.size} linked block(s)",
        categoryLabel = if (isDone) "Completed" else "Task · ${task.priority.name.lowercase().replaceFirstChar { it.uppercase() }}",
        contextDetail = task.lifeDomainId?.let { domainsById[it]?.name } ?: if (item.timeBlocks.isNotEmpty()) {
            "Focus Linked"
        } else {
            task.deadlineDate?.let { UiDateTimeFormatter.formatFriendlyDate(it, selectedDate) } ?: "Open"
        },
        statusBadge = badgeText,
        actionLabel = if (!isDone && task.status == TaskStatus.IN_PROGRESS) "✓ Done" else null,
        onActionClick = if (!isDone && task.status == TaskStatus.IN_PROGRESS) onBadgeClick else null,
        onCardClick = onCardClick,
    )
}

@Composable
internal fun GrowthGoalsSubpage(
    goals: List<GoalWithMilestones>,
    domainsById: Map<String, LifeDomain>,
    onBack: () -> Unit,
    onNewGoal: () -> Unit,
    onOpenGoalDetail: (GoalWithMilestones) -> Unit,
    onToggleMilestone: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
    val blueColors = activityToneColorsFor(ActivityCardTone.BLUE)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(start = spacing.pageHorizontalPadding, end = spacing.pageHorizontalPadding, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Goals & Milestones",
                onBack = onBack,
                actionLabel = "+ Goal",
                onAction = onNewGoal,
            )
        }

        if (goals.isEmpty()) {
            item {
                EmptySectionCard(
                    title = "No active goals",
                    message = "Set meaningful outcomes with optional milestones and Life Domain links.",
                    actionLabel = "+ Goal",
                    onAction = onNewGoal,
                )
            }
        } else {
            items(goals.size, key = { idx -> goals[idx].goal.id }) { idx ->
                val item = goals[idx]
                val domainName = item.goal.lifeDomainId?.let { domainsById[it]?.name } ?: "PERSONAL GROWTH"
                val useMint = idx % 2 == 1 || item.goal.status == GoalStatus.COMPLETED
                val toneColors = if (useMint) mintColors else blueColors
                val pct = (item.progressFraction * 100f).roundToInt()

                SoftMinimalCard(onClick = { onOpenGoalDetail(item) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            val overline = buildString {
                                append(domainName.uppercase(Locale.ENGLISH))
                                item.goal.targetDate?.let {
                                    append(" · TARGET ${UiDateTimeFormatter.formatFriendlyDate(it).uppercase(Locale.ENGLISH)}")
                                }
                            }
                            Text(
                                text = overline,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (useMint) mintColors.primaryText else primaryAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.goal.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(toneColors.tileBackground)
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "$pct%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = toneColors.primaryText,
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = if (useMint) mintColors.primaryText else primaryAccent,
                        trackColor = colors.elevatedSurface,
                    )

                    if (item.milestones.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.elevatedSurface.copy(alpha = 0.55f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                item.milestones.forEach { milestone ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onToggleMilestone(milestone.id) },
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (milestone.isCompleted) mintColors.tileBackground else colors.surface,
                                                )
                                                .border(
                                                    1.2.dp,
                                                    if (milestone.isCompleted) mintColors.primaryText else primaryAccent,
                                                    RoundedCornerShape(6.dp),
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (milestone.isCompleted) {
                                                Text(
                                                    text = "✓",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = mintColors.primaryText,
                                                )
                                            }
                                        }
                                        Text(
                                            text = milestone.title,
                                            fontSize = 12.sp,
                                            fontWeight = if (milestone.isCompleted) FontWeight.Normal else FontWeight.SemiBold,
                                            color = if (milestone.isCompleted) colors.textSecondary else colors.textPrimary,
                                            textDecoration = if (milestone.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            BottomHintBar("Tap milestone to toggle · Tap goal card for linked tasks & edit")
        }
    }
}

@Composable
internal fun GrowthMindReflectionSubpage(
    journals: List<JournalEntry>,
    reflections: List<ReflectionEntry>,
    onBack: () -> Unit,
    onNewJournal: () -> Unit,
    onNewReflection: () -> Unit,
    onOpenJournalDetail: (JournalEntry) -> Unit,
    onArchiveReflection: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val purpleColors = activityToneColorsFor(ActivityCardTone.PURPLE)
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
    val blueColors = activityToneColorsFor(ActivityCardTone.BLUE)
    var activeTab by remember { mutableStateOf(MindReflectionTab.JOURNAL) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(start = spacing.pageHorizontalPadding, end = spacing.pageHorizontalPadding, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Mind & Reflection",
                onBack = onBack,
                actionLabel = "+ Entry",
                onAction = {
                    if (activeTab == MindReflectionTab.JOURNAL) onNewJournal() else onNewReflection()
                },
            )
        }

        item {
            EqualTabFilterBar(
                options = listOf(
                    MindReflectionTab.JOURNAL to "Journal (${journals.size})",
                    MindReflectionTab.REFLECTIONS to "Weekly Reflections (${reflections.size})",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
        }

        item {
            val promptBg = if (colors.isNight) Color(0xFF2B2442) else Color(0xFFDCD3F5)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onNewReflection),
                shape = RoundedCornerShape(16.dp),
                color = promptBg,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "GUIDED PROMPT · WEEKLY CHECK-IN",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = purpleColors.primaryText,
                    )
                    Text(
                        text = "What simplified your focus the most this week?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (colors.isNight) colors.textPrimary else Color(0xFF263746),
                    )
                }
            }
        }

        if (activeTab == MindReflectionTab.JOURNAL) {
            if (journals.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No journal notes yet",
                        message = "Capture freeform thoughts, wins, or reflections whenever helpful.",
                        actionLabel = "+ New Entry",
                        onAction = onNewJournal,
                    )
                }
            } else {
                items(journals, key = { it.id }) { entry ->
                    SoftMinimalCard(onClick = { onOpenJournalDetail(entry) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = UiDateTimeFormatter.formatFriendlyDate(entry.date).uppercase(Locale.ENGLISH),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = v2PrimaryAccentColor(),
                            )
                            entry.moodTag?.takeIf { it.isNotBlank() }?.let { mood ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(mintColors.tileBackground)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = mood,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = mintColors.primaryText,
                                    )
                                }
                            }
                        }
                        if (!entry.title.isNullOrBlank()) {
                            Text(
                                text = entry.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                        Text(
                            text = entry.content,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            if (reflections.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No structured reflections yet",
                        message = "Tap the Guided Prompt above or + Entry to start a reflection.",
                        actionLabel = "+ Structured Reflection",
                        onAction = onNewReflection,
                    )
                }
            } else {
                items(reflections, key = { it.id }) { item ->
                    SoftMinimalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${UiDateTimeFormatter.formatFriendlyDate(item.date).uppercase(Locale.ENGLISH)} · ${
                                    item.templateType.displayName.uppercase(Locale.ENGLISH)
                                }",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(blueColors.tileBackground)
                                    .clickable { onArchiveReflection(item.id) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "Archive",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = blueColors.primaryText,
                                )
                            }
                        }
                        Text(
                            text = item.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = item.responseContent,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }

        item {
            BottomHintBar("Switch cleanly between Journal and Weekly Reflections above")
        }
    }
}

@Composable
internal fun GrowthLearningSkillsSubpage(
    learningItems: List<LearningItem>,
    skills: List<SkillCompetency>,
    domainsById: Map<String, LifeDomain>,
    onBack: () -> Unit,
    onNewLearning: () -> Unit,
    onNewSkill: () -> Unit,
    onOpenLearningDetail: (LearningItem) -> Unit,
    onOpenSkillDetail: (SkillCompetency) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
    val blueColors = activityToneColorsFor(ActivityCardTone.BLUE)
    val amberColors = activityToneColorsFor(ActivityCardTone.AMBER)
    var activeTab by remember { mutableStateOf(LearningSkillsTab.LEARNING) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(start = spacing.pageHorizontalPadding, end = spacing.pageHorizontalPadding, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Learning & Skills",
                onBack = onBack,
                actionLabel = "+ Add",
                onAction = {
                    if (activeTab == LearningSkillsTab.LEARNING) onNewLearning() else onNewSkill()
                },
            )
        }

        item {
            EqualTabFilterBar(
                options = listOf(
                    LearningSkillsTab.LEARNING to "Learning (${learningItems.size})",
                    LearningSkillsTab.SKILLS to "Skills (${skills.size})",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
        }

        if (activeTab == LearningSkillsTab.LEARNING) {
            item {
                Text(
                    text = "ACTIVE STUDY TOPICS",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                )
            }
            if (learningItems.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No learning topics yet",
                        message = "Track books, courses, or study resources calmly.",
                        actionLabel = "+ Add Learning Topic",
                        onAction = onNewLearning,
                    )
                }
            } else {
                items(learningItems.size, key = { idx -> learningItems[idx].id }) { idx ->
                    val item = learningItems[idx]
                    val useMint = item.status == LearningStatus.COMPLETED || idx % 2 == 1
                    val domainLabel = item.lifeDomainId?.let { domainsById[it]?.name } ?: "STUDY"
                    val overlineText = buildString {
                        item.resourceReference?.takeIf { it.isNotBlank() }?.let { append(it.uppercase(Locale.ENGLISH)) }
                            ?: append(domainLabel.uppercase(Locale.ENGLISH))
                        append(" · ${item.status.name.replace('_', ' ')}")
                    }
                    val pillColors = if (useMint) mintColors else blueColors
                    SoftMinimalCard(onClick = { onOpenLearningDetail(item) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = overlineText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (useMint) mintColors.primaryText else primaryAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.topic,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillColors.tileBackground)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${item.progressPercent}%",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = pillColors.primaryText,
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (useMint) mintColors.primaryText else primaryAccent,
                            trackColor = colors.elevatedSurface,
                        )
                    }
                }
            }
        }

        if (activeTab == LearningSkillsTab.SKILLS || skills.isNotEmpty()) {
            item {
                Text(
                    text = "TRACKED SKILLS & PROFICIENCY",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (skills.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No tracked skills yet",
                        message = "Record self-assessed competencies you want to build steadily.",
                        actionLabel = "+ Add Skill",
                        onAction = onNewSkill,
                    )
                }
            } else {
                item {
                    SoftMinimalCard {
                        skills.forEachIndexed { idx, skill ->
                            val dotTone = when {
                                skill.level.rank >= 4 && idx % 2 == 0 -> blueColors
                                skill.level.rank >= 4 -> mintColors
                                else -> amberColors
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenSkillDetail(skill) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = skill.name,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = skill.practiceNotes?.ifBlank { null } ?: skill.level.label,
                                        fontSize = 10.5.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(dotTone.tileBackground)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Lv ${skill.level.rank} ·",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = dotTone.primaryText,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        (1..5).forEach { pip ->
                                            val filled = pip <= skill.level.rank
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (filled) dotTone.primaryText else dotTone.primaryText.copy(alpha = 0.25f),
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                            if (idx < skills.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }

        item {
            BottomHintBar("Tap any topic or skill to update progress, level, or notes")
        }
    }
}

private fun formatNumberClean(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}

private fun formatDurationLabel(minutes: Long): String {
    if (minutes <= 0L) return "0m"
    val hours = minutes / 60L
    val mins = minutes % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins}m"
    }
}

@Composable
internal fun GrowthMissionEvaluationSubpage(
    preset: EvaluationRangePreset,
    summary: MissionEvaluationSummary?,
    onBack: () -> Unit,
    onSelectPreset: (EvaluationRangePreset) -> Unit,
    onApplyCustomRange: (startDate: String, endDate: String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)

    var expandedDomainKey by remember { mutableStateOf<String?>(null) }
    var customStart by remember(summary?.startDate) { mutableStateOf(summary?.startDate.orEmpty()) }
    var customEnd by remember(summary?.endDate) { mutableStateOf(summary?.endDate.orEmpty()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(
            start = spacing.pageHorizontalPadding,
            end = spacing.pageHorizontalPadding,
            bottom = 36.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            SubpageTopHeader(
                title = "Mission Evaluation",
                onBack = onBack,
            )
        }

        item {
            EqualTabFilterBar(
                options = EvaluationRangePreset.entries.map { it to it.label },
                selected = preset,
                onSelect = onSelectPreset,
            )
        }

        if (preset == EvaluationRangePreset.CUSTOM) {
            item {
                SoftMinimalCard {
                    Text(
                        text = "CUSTOM DATE RANGE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAccent,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SoftOutlinedTextField(
                            value = customStart,
                            onValueChange = { customStart = it },
                            label = "Start YYYY-MM-DD",
                            modifier = Modifier.weight(1f),
                        )
                        SoftOutlinedTextField(
                            value = customEnd,
                            onValueChange = { customEnd = it },
                            label = "End YYYY-MM-DD",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SoftPrimaryButton(
                        text = "Apply Range",
                        onClick = { onApplyCustomRange(customStart, customEnd) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (summary != null) {
            item {
                SoftMinimalCard {
                    Text(
                        text = "${UiDateTimeFormatter.formatFriendlyDate(summary.startDate)} – ${UiDateTimeFormatter.formatFriendlyDate(summary.endDate)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTUAL TIME",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = formatDurationLabel(summary.totalActualMinutes),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVITIES",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = "${summary.totalCompletedActivities}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PLANNED",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            Text(
                                text = formatDurationLabel(summary.totalPlannedMinutes),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                            )
                        }
                    }
                    Text(
                        text = "Actual time counts completed ActualActivities only. Planned time excludes cancelled blocks.",
                        fontSize = 10.sp,
                        color = colors.textSecondary,
                    )
                }
            }

            if (summary.missionBreakdown.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No activities in this range",
                        message = "Complete TimeBlocks or log activities with a Mission to see alignment and time distribution.",
                    )
                }
            } else {
                items(
                    summary.missionBreakdown,
                    key = { it.lifeDomainId ?: "__unassigned__" },
                ) { item ->
                    val itemKey = item.lifeDomainId ?: "__unassigned__"
                    val isExpanded = expandedDomainKey == itemKey
                    SoftMinimalCard(
                        onClick = if (item.activities.isNotEmpty()) {
                            {
                                expandedDomainKey = if (isExpanded) null else itemKey
                            }
                        } else {
                            null
                        },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.domainName,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                                item.missionStatement?.let { mission ->
                                    Text(
                                        text = mission,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            StatusBadge(
                                text = "${item.shareOfActualPercent}% actual",
                                backgroundColor = if (item.actualMinutes > 0L) mintColors.tileBackground else colors.elevatedSurface,
                                contentColor = if (item.actualMinutes > 0L) mintColors.primaryText else colors.textSecondary,
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (item.shareOfActualPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = primaryAccent,
                            trackColor = colors.elevatedSurface,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Actual: ${formatDurationLabel(item.actualMinutes)} (${item.completedActivityCount} ${if (item.completedActivityCount == 1) "activity" else "activities"})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Planned: ${formatDurationLabel(item.plannedMinutes)}",
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                            )
                        }

                        if (isExpanded && item.activities.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.5f))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                item.activities.forEach { act ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${UiDateTimeFormatter.formatFriendlyDate(act.date)} · ${act.name}",
                                            fontSize = 11.sp,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatDurationLabel(act.durationMinutes),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryAccent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
