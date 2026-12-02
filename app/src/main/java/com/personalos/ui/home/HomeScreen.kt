package com.personalos.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.DailyRecapSummary
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.ui.components.ActivityCardTone
import com.personalos.ui.components.AddScheduleFullScreenSheet
import com.personalos.ui.components.AddScheduleMode
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.EnrichedActivityCard
import com.personalos.ui.components.EqualTabFilterBar
import com.personalos.ui.components.EventDetailAndFormDialog
import com.personalos.ui.components.FeedbackBanner
import com.personalos.ui.components.FeedbackTone
import com.personalos.ui.components.GradientHeroCard
import com.personalos.ui.components.GradientModalSurface
import com.personalos.ui.components.SkeletonLoadingCard
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.SoftButtonSize
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.TaskDetailAndEditDialog
import com.personalos.ui.components.TaskFormDialog
import com.personalos.ui.components.TimeBlockDetailDialog
import com.personalos.ui.components.TimeTileContent
import com.personalos.ui.components.UiDateTimeFormatter
import com.personalos.ui.components.activityToneColorsFor
import com.personalos.ui.components.v2OnPrimaryAccentColor
import com.personalos.ui.components.v2PrimaryAccentColor
import com.personalos.ui.growth.HabitCreateDialog
import com.personalos.ui.growth.JournalCreateDialog
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun HomeRoute(
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToGrowth: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onNavigateToCalendar = onNavigateToCalendar,
        onNavigateToGrowth = onNavigateToGrowth,
        onSetUpcomingFilter = viewModel::setUpcomingFilter,
        onToggleShowCompleted = viewModel::toggleShowCompleted,
        onCompleteTimeBlock = viewModel::completeTimeBlock,
        onSkipTimeBlock = viewModel::skipTimeBlock,
        onCancelTimeBlock = viewModel::cancelTimeBlock,
        onRescheduleTimeBlock = { id, newDate, startHm, endHm ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.rescheduleTimeBlock(id, newDate, start, end)
            }
        },
        onUpdateTimeBlock = viewModel::updateTimeBlock,
        onDeleteTimeBlock = viewModel::deleteTimeBlock,
        onScheduleTimeBlockSeries = viewModel::scheduleTimeBlockSeries,
        onUpdateTimeBlockSeriesFromPivot = viewModel::updateTimeBlockSeriesFromPivot,
        onDeleteUpcomingInSeries = viewModel::deleteUpcomingPlannedInSeries,
        onDeleteAllInSeries = viewModel::deleteAllPlannedInSeries,
        onToggleBinaryHabit = viewModel::quickToggleBinaryHabit,
        onQuickCreateTimeBlock = { title, date, startHm, endHm, taskId, note, lifeDomainId ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.quickCreateTimeBlock(
                    title = title,
                    startAt = start,
                    endAt = end,
                    date = date,
                    taskId = taskId,
                    note = note,
                    lifeDomainId = lifeDomainId,
                )
            }
        },
        onQuickCreateEvent = { title, date, startHm, endHm, location, note ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.quickCreateEvent(
                    title = title,
                    startAt = start,
                    endAt = end,
                    date = date,
                    location = location,
                    note = note,
                )
            }
        },
        onQuickRecordActivity = viewModel::quickRecordActivity,
        onQuickCreateTask = viewModel::quickCreateTask,
        onQuickCreateHabit = viewModel::quickCreateHabit,
        onQuickCreateJournal = viewModel::quickCreateJournalEntry,
        onUpdateTaskStatus = viewModel::updateTaskStatus,
        onUpdateTask = viewModel::updateTask,
        onArchiveTask = viewModel::archiveTask,
        onScheduleTimeBlockForTask = { taskId, title, date, startHm, endHm, note, lifeDomainId, inheritIfUnspecified ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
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
        onSetRecapVisible = viewModel::setRecapVisible,
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

private sealed interface HomeUpcomingItem {
    val sortKey: Long
    val isToday: Boolean
    val isCompleted: Boolean

    data class BlockItem(
        val block: TimeBlock,
        override val sortKey: Long,
        override val isToday: Boolean,
    ) : HomeUpcomingItem {
        override val isCompleted: Boolean get() = block.status == TimeBlockStatus.COMPLETED
    }

    data class EventItem(
        val event: Event,
        override val sortKey: Long,
        override val isToday: Boolean,
    ) : HomeUpcomingItem {
        override val isCompleted: Boolean get() = event.status == EventStatus.CANCELLED
    }

    data class TaskItem(
        val taskWithBlocks: TaskWithTimeBlocks,
        override val sortKey: Long,
        override val isToday: Boolean,
    ) : HomeUpcomingItem {
        override val isCompleted: Boolean get() = taskWithBlocks.task.status == TaskStatus.COMPLETED
    }

    data class HabitItem(
        val habit: Habit,
        val completed: Boolean,
        override val sortKey: Long,
    ) : HomeUpcomingItem {
        override val isToday: Boolean = true
        override val isCompleted: Boolean get() = completed
    }
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onCompleteTimeBlock: (String) -> Unit,
    onSkipTimeBlock: (String) -> Unit,
    onToggleBinaryHabit: (String) -> Unit,
    onQuickCreateTimeBlock: (title: String, date: String, startHm: String, endHm: String, taskId: String?, note: String?, lifeDomainId: String?) -> Unit,
    onQuickRecordActivity: (name: String, minutes: Long, category: String?, note: String?, lifeDomainId: String?) -> Unit,
    onQuickCreateTask: (
        title: String,
        priority: TaskPriority,
        deadlineDate: String?,
        description: String?,
        recurrencePattern: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
    ) -> Unit,
    onSetRecapVisible: (Boolean) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToCalendar: () -> Unit = {},
    onNavigateToGrowth: () -> Unit = {},
    onSetUpcomingFilter: (HomeUpcomingFilter) -> Unit = {},
    onToggleShowCompleted: () -> Unit = {},
    onQuickCreateEvent: (title: String, date: String, startHm: String, endHm: String, location: String?, note: String?) -> Unit = { _, _, _, _, _, _ -> },
    onQuickCreateHabit: (name: String, trackingType: HabitTrackingType, frequency: HabitFrequency, targetValue: Double, unit: String?, lifeDomainId: String?) -> Unit = { _, _, _, _, _, _ -> },
    onQuickCreateJournal: (title: String?, content: String, moodTag: String?, lifeDomainId: String?) -> Unit = { _, _, _, _ -> },
    onCancelTimeBlock: (String) -> Unit = {},
    onRescheduleTimeBlock: (id: String, newDate: String, startHm: String, endHm: String) -> Unit = { _, _, _, _ -> },
    onUpdateTimeBlock: (TimeBlock) -> Unit = {},
    onDeleteTimeBlock: (String) -> Unit = {},
    onScheduleTimeBlockSeries: (
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
        inheritIfUnspecified: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onUpdateTimeBlockSeriesFromPivot: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteUpcomingInSeries: (seriesId: String, pivotDate: String) -> Unit = { _, _ -> },
    onDeleteAllInSeries: (seriesId: String) -> Unit = {},
    onUpdateTaskStatus: (String, TaskStatus) -> Unit = { _, _ -> },
    onUpdateTask: (Task) -> Unit = {},
    onArchiveTask: (String) -> Unit = {},
    onScheduleTimeBlockForTask: (
        taskId: String,
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        note: String?,
        lifeDomainId: String?,
        inheritIfUnspecified: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val todayDate = state.selectedDate.ifBlank { LocalDate.now().toString() }

    var showScheduleSheet by remember { mutableStateOf(false) }
    var showQuickTaskDialog by remember { mutableStateOf(false) }
    var showQuickHabitDialog by remember { mutableStateOf(false) }
    var showQuickJournalDialog by remember { mutableStateOf(false) }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }
    var selectedTimeBlockId by remember { mutableStateOf<String?>(null) }
    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    var scheduleForTask by remember { mutableStateOf<TaskWithTimeBlocks?>(null) }

    val tasksWithBlocks = remember(state.activeTasksWithBlocks, state.activeTasks) {
        if (state.activeTasksWithBlocks.isNotEmpty()) {
            state.activeTasksWithBlocks
        } else {
            state.activeTasks.map { TaskWithTimeBlocks(it, emptyList()) }
        }
    }
    val tasksById = remember(tasksWithBlocks) { tasksWithBlocks.associateBy { it.task.id } }
    val domainsById = remember(state.lifeDomains) { state.lifeDomains.associateBy { it.id } }

    // Top Focus Goal or Priority Task
    val topGoal = remember(state.activeGoals) { state.activeGoals.firstOrNull() }
    val topOpenTask = remember(tasksWithBlocks) {
        tasksWithBlocks
            .filter { it.task.status != TaskStatus.COMPLETED }
            .sortedByDescending { it.task.priority.ordinal }
            .firstOrNull()
    }

    // Determine "Up Next" spotlight item from today's open TimeBlocks or Events
    val upNextBlock = remember(state.upcomingBlocks) {
        state.upcomingBlocks
            .filter { it.status == TimeBlockStatus.PLANNED }
            .minByOrNull { it.startAt }
    }
    val upNextEvent = remember(state.scheduledEvents, upNextBlock) {
        if (upNextBlock != null) {
            null
        } else {
            state.scheduledEvents
                .filter { it.status == EventStatus.SCHEDULED }
                .minByOrNull { it.startAt }
        }
    }

    // Build unified Upcoming Activities list (combining week TimeBlocks, Events, Pending Habits & Due Tasks)
    val allUpcomingItems = remember(
        state.weekUpcomingBlocks,
        state.upcomingBlocks,
        state.weekUpcomingEvents,
        state.scheduledEvents,
        tasksWithBlocks,
        state.activeHabits,
        state.habitLogsByHabitId,
        upNextBlock,
        upNextEvent,
        todayDate,
    ) {
        val result = mutableListOf<HomeUpcomingItem>()
        val sourceBlocks = if (state.weekUpcomingBlocks.isNotEmpty()) state.weekUpcomingBlocks else state.upcomingBlocks
        val sourceEvents = if (state.weekUpcomingEvents.isNotEmpty()) state.weekUpcomingEvents else state.scheduledEvents

        sourceBlocks
            .filter { it.id != upNextBlock?.id && it.status != TimeBlockStatus.CANCELLED && it.status != TimeBlockStatus.SKIPPED }
            .forEach { block ->
                result += HomeUpcomingItem.BlockItem(
                    block = block,
                    sortKey = block.startAt,
                    isToday = block.date == todayDate,
                )
            }

        sourceEvents
            .filter { it.id != upNextEvent?.id && it.status != EventStatus.CANCELLED }
            .forEach { ev ->
                result += HomeUpcomingItem.EventItem(
                    event = ev,
                    sortKey = ev.startAt,
                    isToday = ev.date == todayDate,
                )
            }

        state.activeHabits.forEachIndexed { idx, habit ->
            val completed = state.habitLogsByHabitId[habit.id]?.isCompleted == true
            result += HomeUpcomingItem.HabitItem(
                habit = habit,
                completed = completed,
                sortKey = Long.MAX_VALUE / 4 + idx,
            )
        }

        tasksWithBlocks.forEachIndexed { idx, item ->
            val deadline = item.task.deadlineDate
            val isTodayTask = deadline == todayDate
            val next7End = runCatching { DateTimeUtils.toIsoDate(DateTimeUtils.parseIsoDate(todayDate).plusDays(6L)) }.getOrNull()
            val isInWindow = deadline == null || (next7End != null && deadline <= next7End)
            if (isInWindow) {
                result += HomeUpcomingItem.TaskItem(
                    taskWithBlocks = item,
                    sortKey = Long.MAX_VALUE / 2 + idx,
                    isToday = isTodayTask,
                )
            }
        }
        result.sortedBy { it.sortKey }
    }

    val completedItemsCount = remember(allUpcomingItems) { allUpcomingItems.count { it.isCompleted } }
    val visibleByCompletion = remember(allUpcomingItems, state.showCompleted) {
        if (state.showCompleted) allUpcomingItems else allUpcomingItems.filterNot { it.isCompleted }
    }
    val countAll = visibleByCompletion.size
    val countToday = remember(visibleByCompletion) { visibleByCompletion.count { it.isToday } }
    val countNext7 = remember(visibleByCompletion) { visibleByCompletion.count { !it.isToday } }
    val filteredUpcoming = remember(visibleByCompletion, state.upcomingFilter) {
        when (state.upcomingFilter) {
            HomeUpcomingFilter.ALL -> visibleByCompletion
            HomeUpcomingFilter.TODAY -> visibleByCompletion.filter { it.isToday }
            HomeUpcomingFilter.NEXT_7_DAYS -> visibleByCompletion.filter { !it.isToday }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = spacing.pageHorizontalPadding, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val upperDate = runCatching {
                    LocalDate.parse(todayDate).format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
                }.getOrDefault(todayDate.uppercase())
                Text(
                    text = "$upperDate · Calendar >",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onNavigateToCalendar),
                )
                Text(
                    text = "${dynamicGreeting()}, ${state.displayName}",
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        state.errorMessage?.let { err ->
            item {
                FeedbackBanner(
                    message = err,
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
                    TodaysFocusCard(
                        focusDomainLabel = when {
                            topGoal != null -> {
                                val domainName = topGoal.goal.lifeDomainId?.let { domainsById[it]?.name } ?: "Personal Growth"
                                "Goal · $domainName"
                            }
                            topOpenTask != null -> "Priority · ${topOpenTask.task.priority.name.lowercase().replaceFirstChar { it.uppercase() }}"
                            else -> "Intention"
                        },
                        focusTitle = when {
                            topGoal != null -> topGoal.goal.title
                            topOpenTask != null -> topOpenTask.task.title
                            else -> "Set your main focus for today"
                        },
                        focusSubtitle = when {
                            topGoal != null -> {
                                topGoal.milestones.firstOrNull { !it.isCompleted }?.title
                                    ?: topGoal.goal.description
                                    ?: "Keep moving step by step at a calm pace."
                            }
                            topOpenTask != null -> {
                                topOpenTask.task.description
                                    ?: "Linked to ${topOpenTask.timeBlocks.size} planned block(s)."
                            }
                            else -> "Open Growth to add a goal or capture your top task."
                        },
                        onClick = {
                            if (topOpenTask != null && topGoal == null) {
                                selectedTaskId = topOpenTask.task.id
                            } else {
                                onNavigateToGrowth()
                            }
                        },
                    )
                }
            }

            state.recap?.let { recap ->
                item {
                    Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                        TodayProgressCockpitCard(
                            recap = recap,
                            totalTasks = tasksWithBlocks.size,
                            completedTasks = tasksWithBlocks.count { it.task.status == TaskStatus.COMPLETED },
                            onClick = { onSetRecapVisible(true) },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.pageHorizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuickActionPill(
                        label = "+ Task",
                        tone = ActivityCardTone.BLUE,
                        onClick = { showQuickTaskDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionPill(
                        label = "+ Schedule",
                        tone = ActivityCardTone.BLUE,
                        onClick = { showScheduleSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionPill(
                        label = "+ Habit",
                        tone = ActivityCardTone.MINT,
                        onClick = { showQuickHabitDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionPill(
                        label = "+ Journal",
                        tone = ActivityCardTone.PURPLE,
                        onClick = { showQuickJournalDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                    when {
                        upNextBlock != null -> {
                            val linkedTaskTitle = upNextBlock.taskId?.let { tasksById[it]?.task?.title }
                            val startHm = UiDateTimeFormatter.formatEpochToHourMinute(upNextBlock.startAt, upNextBlock.zoneId)
                            val endHm = UiDateTimeFormatter.formatEpochToHourMinute(upNextBlock.endAt, upNextBlock.zoneId)
                            val durationMins = max(1L, upNextBlock.durationMinutes)
                            val countdown = formatRelativeCountdown(upNextBlock.startAt, upNextBlock.endAt)
                            val metaText = buildString {
                                append("$startHm - $endHm (${durationMins}m)")
                                if (!linkedTaskTitle.isNullOrBlank()) {
                                    append(" · $linkedTaskTitle")
                                }
                            }
                            UpNextHeroCard(
                                overline = "UP NEXT · FOCUS BLOCK",
                                countdownBadge = countdown,
                                title = upNextBlock.title,
                                metadata = metaText,
                                ctaLabel = if (countdown == "Now") "✓ Complete Active Block" else "Open & Start Session",
                                onCtaClick = {
                                    if (countdown == "Now") {
                                        onCompleteTimeBlock(upNextBlock.id)
                                    } else {
                                        selectedTimeBlockId = upNextBlock.id
                                    }
                                },
                                onCardClick = { selectedTimeBlockId = upNextBlock.id },
                            )
                        }
                        upNextEvent != null -> {
                            val startHm = UiDateTimeFormatter.formatEpochToHourMinute(upNextEvent.startAt, upNextEvent.zoneId)
                            val endHm = UiDateTimeFormatter.formatEpochToHourMinute(upNextEvent.endAt, upNextEvent.zoneId)
                            val durationMins = max(1L, (upNextEvent.endAt - upNextEvent.startAt) / 60_000L)
                            val metaText = buildString {
                                append("$startHm - $endHm (${durationMins}m)")
                                upNextEvent.location?.let { append(" · $it") }
                            }
                            UpNextHeroCard(
                                overline = "UP NEXT · EVENT",
                                countdownBadge = formatRelativeCountdown(upNextEvent.startAt, upNextEvent.endAt),
                                title = upNextEvent.title,
                                metadata = metaText,
                                ctaLabel = "View Event Details",
                                onCtaClick = { selectedEvent = upNextEvent },
                                onCardClick = { selectedEvent = upNextEvent },
                            )
                        }
                        else -> {
                            SoftMinimalCard(
                                onClick = { showScheduleSheet = true },
                                borderColor = primaryAccent.copy(alpha = 0.4f),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "UP NEXT",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryAccent,
                                        )
                                        Text(
                                            text = "Open schedule ready for focus",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                        )
                                    }
                                    StatusBadge(
                                        text = "+ Schedule",
                                        backgroundColor = primaryAccent,
                                        contentColor = v2OnPrimaryAccentColor(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "UPCOMING ACTIVITIES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                        )
                        if (completedItemsCount > 0) {
                            Text(
                                text = if (state.showCompleted) {
                                    "Hide completed ($completedItemsCount)"
                                } else {
                                    "Show completed ($completedItemsCount)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                modifier = Modifier.clickable(role = Role.Button, onClick = onToggleShowCompleted),
                            )
                        }
                    }

                    EqualTabFilterBar(
                        options = listOf(
                            HomeUpcomingFilter.ALL to "All ($countAll)",
                            HomeUpcomingFilter.TODAY to "Today ($countToday)",
                            HomeUpcomingFilter.NEXT_7_DAYS to "Next 7 Days ($countNext7)",
                        ),
                        selected = state.upcomingFilter,
                        onSelect = onSetUpcomingFilter,
                    )
                }
            }

            if (filteredUpcoming.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                        EmptySectionCard(
                            title = "A calm, clear list",
                            message = "Nothing pending in this filter yet. Add a session or task whenever you're ready.",
                            actionLabel = "+ Schedule Activity",
                            onAction = { showScheduleSheet = true },
                        )
                    }
                }
            } else {
                items(
                    items = filteredUpcoming,
                    key = { item ->
                        when (item) {
                            is HomeUpcomingItem.BlockItem -> "blk-${item.block.id}"
                            is HomeUpcomingItem.EventItem -> "evt-${item.event.id}"
                            is HomeUpcomingItem.HabitItem -> "hab-${item.habit.id}"
                            is HomeUpcomingItem.TaskItem -> "tsk-${item.taskWithBlocks.task.id}"
                        }
                    },
                ) { item ->
                    Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                        when (item) {
                            is HomeUpcomingItem.BlockItem -> {
                                val block = item.block
                                val startHm = UiDateTimeFormatter.formatEpochToHourMinute(block.startAt, block.zoneId)
                                val endHm = UiDateTimeFormatter.formatEpochToHourMinute(block.endAt, block.zoneId)
                                val durMins = max(1L, block.durationMinutes)
                                val linkedTitle = block.taskId?.let { tasksById[it]?.task?.title }
                                val isDone = block.status == TimeBlockStatus.COMPLETED
                                val countdown = formatRelativeCountdown(block.startAt, block.endAt)
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.TimeRange(startHm, endHm, "$durMins min"),
                                    tone = if (isDone) ActivityCardTone.MINT else ActivityCardTone.BLUE,
                                    title = block.title,
                                    subtitle = block.note?.ifBlank { null }
                                        ?: linkedTitle
                                        ?: UiDateTimeFormatter.formatFriendlyDate(block.date, todayDate),
                                    categoryLabel = if (isDone) "Focus Block" else if (countdown == "Now") "Focus Block · Now" else "Focus Block",
                                    contextDetail = block.lifeDomainId?.let { domainsById[it]?.name }
                                        ?: if (block.isDailyRecurringOrSingle()) UiDateTimeFormatter.formatFriendlyDate(block.date, todayDate) else linkedTitle,
                                    isActiveHighlighted = countdown == "Now" && !isDone,
                                    statusBadge = if (isDone) "Done ✓" else if (item.isToday) countdown else UiDateTimeFormatter.formatFriendlyDate(block.date, todayDate),
                                    actionLabel = if (!isDone && block.status == TimeBlockStatus.PLANNED && item.isToday) "✓ Complete" else null,
                                    onActionClick = if (!isDone && block.status == TimeBlockStatus.PLANNED && item.isToday) {
                                        { onCompleteTimeBlock(block.id) }
                                    } else {
                                        null
                                    },
                                    onCardClick = { selectedTimeBlockId = block.id },
                                )
                            }
                            is HomeUpcomingItem.EventItem -> {
                                val ev = item.event
                                val startHm = UiDateTimeFormatter.formatEpochToHourMinute(ev.startAt, ev.zoneId)
                                val endHm = UiDateTimeFormatter.formatEpochToHourMinute(ev.endAt, ev.zoneId)
                                val durMins = max(1L, (ev.endAt - ev.startAt) / 60_000L)
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.TimeRange(startHm, endHm, "$durMins min"),
                                    tone = ActivityCardTone.PURPLE,
                                    title = ev.title,
                                    subtitle = ev.note?.ifBlank { null } ?: ev.location ?: "Fixed calendar event",
                                    categoryLabel = "Event",
                                    contextDetail = ev.location ?: UiDateTimeFormatter.formatFriendlyDate(ev.date, todayDate),
                                    statusBadge = if (item.isToday) formatRelativeCountdown(ev.startAt, ev.endAt) else UiDateTimeFormatter.formatFriendlyDate(ev.date, todayDate),
                                    onCardClick = { selectedEvent = ev },
                                )
                            }
                            is HomeUpcomingItem.HabitItem -> {
                                val habit = item.habit
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.DueDate(
                                        primaryLine = if (habit.trackingType == HabitTrackingType.BINARY) "DAILY" else "HABIT",
                                        secondaryLine = if (habit.trackingType == HabitTrackingType.DURATION) {
                                            habit.unit ?: "min"
                                        } else {
                                            habit.frequency.name.take(5)
                                        },
                                    ),
                                    tone = ActivityCardTone.MINT,
                                    title = habit.name,
                                    subtitle = habit.description?.ifBlank { null } ?: "Daily rhythm check-in",
                                    categoryLabel = "Habit",
                                    contextDetail = habit.lifeDomainId?.let { domainsById[it]?.name }
                                        ?: habit.frequency.name.lowercase().replaceFirstChar { it.uppercase() },
                                    statusBadge = if (item.completed) "Done ✓" else "Today",
                                    actionLabel = if (!item.completed && habit.trackingType == HabitTrackingType.BINARY) "✓ Done" else null,
                                    onActionClick = if (!item.completed && habit.trackingType == HabitTrackingType.BINARY) {
                                        { onToggleBinaryHabit(habit.id) }
                                    } else {
                                        null
                                    },
                                    onCardClick = onNavigateToGrowth,
                                )
                            }
                            is HomeUpcomingItem.TaskItem -> {
                                val task = item.taskWithBlocks.task
                                val friendlyDue = task.deadlineDate?.let { UiDateTimeFormatter.formatFriendlyDate(it, todayDate) } ?: "Open"
                                val dueBadge = task.deadlineDate?.let { d ->
                                    if (d == todayDate) "TODAY" else UiDateTimeFormatter.shortMonthDay(d).uppercase()
                                } ?: task.priority.name.take(3)
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.DueDate(
                                        primaryLine = dueBadge,
                                        secondaryLine = task.priority.name.lowercase().replaceFirstChar { it.uppercase() },
                                    ),
                                    tone = ActivityCardTone.AMBER,
                                    title = task.title,
                                    subtitle = task.description?.ifBlank { null } ?: "${item.taskWithBlocks.timeBlocks.size} linked block(s)",
                                    categoryLabel = "Task Due",
                                    contextDetail = task.lifeDomainId?.let { domainsById[it]?.name } ?: friendlyDue,
                                    statusBadge = if (task.status == TaskStatus.COMPLETED) "Done ✓" else friendlyDue,
                                    statusBadgeTone = if (task.status == TaskStatus.COMPLETED) ActivityCardTone.MINT else ActivityCardTone.AMBER,
                                    onCardClick = { selectedTaskId = task.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isRecapSheetVisible && state.recap != null) {
        DailyRecapDialog(
            recap = state.recap,
            activeHabits = state.activeHabits,
            habitLogsByHabitId = state.habitLogsByHabitId,
            onDismiss = { onSetRecapVisible(false) },
        )
    }

    if (showScheduleSheet) {
        AddScheduleFullScreenSheet(
            defaultDate = todayDate,
            initialMode = AddScheduleMode.FOCUS_BLOCK,
            availableTasks = state.activeTasks,
            availableDomains = state.lifeDomains,
            onDismiss = { showScheduleSheet = false },
            onCreateTimeBlock = { title, date, startHm, endHm, taskId, note, recurrence, recurrenceDays, lifeDomainId, inheritIfUnspecified ->
                onScheduleTimeBlockSeries(
                    title,
                    date,
                    startHm,
                    endHm,
                    taskId,
                    note,
                    recurrence,
                    recurrenceDays,
                    lifeDomainId,
                    inheritIfUnspecified,
                )
            },
            onCreateEvent = onQuickCreateEvent,
            onRecordActivity = onQuickRecordActivity,
        )
    }

    if (showQuickTaskDialog) {
        TaskFormDialog(
            domains = state.lifeDomains,
            onDismiss = { showQuickTaskDialog = false },
            onConfirm = { title, priority, deadline, desc, recurrence, recurrenceDays, domainId ->
                onQuickCreateTask(title, priority, deadline, desc, recurrence, recurrenceDays, domainId)
                showQuickTaskDialog = false
            },
        )
    }

    if (showQuickHabitDialog) {
        HabitCreateDialog(
            domains = state.lifeDomains,
            onDismiss = { showQuickHabitDialog = false },
            onConfirm = { name, type, freq, target, unit, domainId ->
                onQuickCreateHabit(name, type, freq, target, unit, domainId)
                showQuickHabitDialog = false
            },
        )
    }

    if (showQuickJournalDialog) {
        JournalCreateDialog(
            domains = state.lifeDomains,
            selectedDate = todayDate,
            onDismiss = { showQuickJournalDialog = false },
            onConfirm = { title, content, mood, domainId ->
                onQuickCreateJournal(title, content, mood, domainId)
                showQuickJournalDialog = false
            },
        )
    }

    selectedTaskId?.let { id ->
        val taskWithBlocks = tasksById[id]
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
            defaultDate = todayDate,
            initialMode = AddScheduleMode.FOCUS_BLOCK,
            initialTask = taskWithBlocks.task,
            availableTasks = state.activeTasks,
            availableDomains = state.lifeDomains,
            onDismiss = { scheduleForTask = null },
            onCreateTimeBlock = { title, date, startHm, endHm, taskId, note, recurrence, recurrenceDays, lifeDomainId, inheritIfUnspecified ->
                onScheduleTimeBlockSeries(
                    title,
                    date,
                    startHm,
                    endHm,
                    taskId ?: taskWithBlocks.task.id,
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

    selectedTimeBlockId?.let { blockId ->
        val block = (state.weekUpcomingBlocks + state.upcomingBlocks).find { it.id == blockId }
        if (block != null) {
            TimeBlockDetailDialog(
                block = block,
                linkedTaskTitle = block.taskId?.let { tasksById[it]?.task?.title },
                availableTasks = state.activeTasks,
                availableDomains = state.lifeDomains,
                onDismiss = { selectedTimeBlockId = null },
                onComplete = { onCompleteTimeBlock(block.id) },
                onSkip = { onSkipTimeBlock(block.id) },
                onCancel = { onCancelTimeBlock(block.id) },
                onReschedule = { newDate, startHm, endHm ->
                    onRescheduleTimeBlock(block.id, newDate, startHm, endHm)
                },
                onSaveEdit = { edited -> onUpdateTimeBlock(edited) },
                onDelete = {
                    onDeleteTimeBlock(block.id)
                    selectedTimeBlockId = null
                },
                onSaveSeriesEdit = { pivotBlock, newTitle, newPivotDate, startHm, endHm, taskId, newNote, newDomainId, newRecurrence, newRecurrenceDays ->
                    onUpdateTimeBlockSeriesFromPivot(
                        pivotBlock,
                        newTitle,
                        newPivotDate,
                        startHm,
                        endHm,
                        taskId,
                        newNote,
                        newDomainId,
                        newRecurrence,
                        newRecurrenceDays,
                    )
                    selectedTimeBlockId = null
                },
                onDeleteUpcomingInSeries = {
                    block.seriesId?.let { sId ->
                        onDeleteUpcomingInSeries(sId, block.seriesOccurrenceDate ?: block.date)
                    }
                    selectedTimeBlockId = null
                },
                onDeleteAllInSeries = {
                    block.seriesId?.let { sId ->
                        onDeleteAllInSeries(sId)
                    }
                    selectedTimeBlockId = null
                },
            )
        }
    }

    selectedEvent?.let { ev ->
        EventDetailAndFormDialog(
            event = ev,
            defaultDate = ev.date,
            onDismiss = { selectedEvent = null },
            onSave = { _, _, _, _, _, _ -> selectedEvent = null },
        )
    }
}

@Composable
private fun TodaysFocusCard(
    focusDomainLabel: String,
    focusTitle: String,
    focusSubtitle: String,
    onClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TODAY'S FOCUS",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                )
                Text(
                    text = focusDomainLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = focusTitle,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = focusSubtitle,
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TodayProgressCockpitCard(
    recap: DailyRecapSummary,
    totalTasks: Int,
    completedTasks: Int,
    onClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val totalUnits = recap.plannedBlockCount + totalTasks + recap.activeHabitCount
    val doneUnits = recap.completedBlockCount + completedTasks + recap.completedHabitCount
    val progress = if (totalUnits > 0) (doneUnits.toFloat() / totalUnits.toFloat()).coerceIn(0f, 1f) else 0f
    val percent = (progress * 100f).roundToInt()

    val heroTextColor = if (colors.isNight) colors.textPrimary else Color.White
    val heroSubColor = if (colors.isNight) colors.textSecondary else Color.White.copy(alpha = 0.85f)
    val trackColor = if (colors.isNight) colors.border.copy(alpha = 0.8f) else Color(0xFF1F4E78)

    GradientHeroCard(
        modifier = Modifier
            .clip(PersonalOSTheme.shapes.largeCard)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "TODAY'S PROGRESS",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = heroSubColor,
            )
            Text(
                text = "Daily Recap >",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (colors.isNight) colors.primary else Color.White,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(80.dp)) {
                    val strokeWidth = 8.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = if (colors.isNight) colors.primary else Color(0xFFA9DCC8),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$percent%",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = heroTextColor,
                    )
                    Text(
                        text = if (totalUnits == 0) "Open" else "Complete",
                        fontSize = 9.5.sp,
                        color = heroSubColor,
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                HeroProgressBarRow(
                    label = "Time Blocks",
                    countText = "${recap.completedBlockCount}/${recap.plannedBlockCount}",
                    fraction = if (recap.plannedBlockCount > 0) {
                        recap.completedBlockCount.toFloat() / recap.plannedBlockCount.toFloat()
                    } else 0f,
                    barColor = Color(0xFFA9DCC8),
                    trackColor = trackColor,
                    textColor = heroTextColor,
                )
                HeroProgressBarRow(
                    label = "Tasks",
                    countText = "$completedTasks/$totalTasks",
                    fraction = if (totalTasks > 0) completedTasks.toFloat() / totalTasks.toFloat() else 0f,
                    barColor = Color(0xFF75B9E7),
                    trackColor = trackColor,
                    textColor = heroTextColor,
                )
                HeroProgressBarRow(
                    label = "Habits",
                    countText = "${recap.completedHabitCount}/${recap.activeHabitCount}",
                    fraction = if (recap.activeHabitCount > 0) {
                        recap.completedHabitCount.toFloat() / recap.activeHabitCount.toFloat()
                    } else 0f,
                    barColor = Color(0xFFF3D98B),
                    trackColor = trackColor,
                    textColor = heroTextColor,
                )
            }
        }
    }
}

@Composable
private fun HeroProgressBarRow(
    label: String,
    countText: String,
    fraction: Float,
    barColor: Color,
    trackColor: Color,
    textColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = textColor)
            Text(text = countText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = textColor)
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = trackColor,
        )
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    tone: ActivityCardTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val toneColors = activityToneColorsFor(tone)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = toneColors.primaryText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UpNextHeroCard(
    overline: String,
    countdownBadge: String,
    title: String,
    metadata: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    onCardClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.5.dp, primaryAccent),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = overline,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(mintColors.tileBackground)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = countdownBadge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = mintColors.primaryText,
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(primaryAccent)
                    .clickable(role = Role.Button, onClick = onCtaClick)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = ctaLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = v2OnPrimaryAccentColor(),
                )
            }
        }
    }
}

private fun TimeBlock.isDailyRecurringOrSingle(): Boolean = true

private fun dynamicGreeting(): String {
    val hour = LocalTime.now().hour
    return when {
        hour < 12 -> "Good Morning"
        hour < 17 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

private fun formatRelativeCountdown(startAt: Long, endAt: Long): String {
    val now = Instant.now().toEpochMilli()
    if (now in startAt..endAt) return "Now"
    val diffMins = ((startAt - now) / 60_000L)
    return when {
        diffMins <= 0L -> "Scheduled"
        diffMins < 60L -> "In ${diffMins}m"
        else -> {
            val hrs = diffMins / 60L
            "In ${hrs}h"
        }
    }
}

@Composable
private fun DailyRecapDialog(
    recap: DailyRecapSummary,
    activeHabits: List<Habit>,
    habitLogsByHabitId: Map<String, HabitLog>,
    onDismiss: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    val heroTextColor = if (colors.isNight) colors.textPrimary else Color.White
    val heroSubColor = if (colors.isNight) colors.textSecondary else Color.White.copy(alpha = 0.88f)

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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${UiDateTimeFormatter.formatReadableDate(recap.date)} · END OF DAY",
                            style = typography.overline,
                            color = colors.primary,
                        )
                        Text(
                            text = "Daily Recap",
                            style = typography.h2,
                            color = colors.textPrimary,
                        )
                    }
                    SoftSecondaryButton(
                        text = "Close",
                        onClick = onDismiss,
                        size = SoftButtonSize.COMPACT,
                    )
                }

                GradientHeroCard {
                    Text(
                        text = "Focused Time Today",
                        style = typography.caption,
                        color = heroSubColor,
                    )
                    Text(
                        text = UiDateTimeFormatter.formatMinutesAsHoursMinutes(recap.actualMinutes),
                        style = typography.display,
                        color = heroTextColor,
                    )
                    Text(
                        text = "${recap.actualMinutes} min actual · ${recap.plannedMinutes} min planned · " +
                            "${recap.skippedBlockCount} skipped · ${recap.cancelledBlockCount} cancelled · " +
                            "${recap.pendingBlockCount} pending",
                        style = typography.caption,
                        color = heroSubColor,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                        StatusBadge(
                            text = "${recap.completedBlockCount}/${recap.plannedBlockCount} Blocks Done",
                            backgroundColor = if (colors.isNight) colors.primary else Color(0xFF263746),
                            contentColor = if (colors.isNight) colors.onPrimary else Color.White,
                        )
                        StatusBadge(
                            text = "${recap.completedHabitCount}/${recap.activeHabitCount} Habits Done",
                            backgroundColor = colors.categoryWellbeing,
                        )
                    }
                }

                Text(
                    text = "Completed & Logged Activities",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                if (recap.actualActivities.isEmpty()) {
                    EmptySectionCard(
                        title = "No activities logged yet",
                        message = "Complete a planned TimeBlock or log a spontaneous activity when ready.",
                    )
                } else {
                    recap.actualActivities.forEach { activity ->
                        SoftMinimalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${activity.name} (${activity.durationMinutes}m)",
                                    style = typography.label,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusBadge(
                                    text = if (activity.timeBlockId != null) "Completed" else "Spontaneous",
                                    backgroundColor = if (activity.timeBlockId != null) {
                                        colors.categoryWellbeing
                                    } else {
                                        colors.elevatedSurface
                                    },
                                )
                            }
                        }
                    }
                }

                if (activeHabits.isNotEmpty()) {
                    Text(
                        text = "Habit Snapshot",
                        style = typography.h4,
                        color = colors.textPrimary,
                    )
                    activeHabits.forEach { habit ->
                        val log = habitLogsByHabitId[habit.id]
                        val met = log?.isCompleted == true
                        SoftMinimalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(habit.name, style = typography.label, color = colors.textPrimary)
                                    val detail = if (habit.trackingType == HabitTrackingType.BINARY) {
                                        habit.frequency.name
                                    } else {
                                        "${log?.recordedValue ?: 0.0} ${habit.unit.orEmpty()}".trim()
                                    }
                                    Text(detail, style = typography.caption, color = colors.textSecondary)
                                }
                                StatusBadge(
                                    text = if (met) "Met" else "In Progress",
                                    backgroundColor = if (met) colors.categoryWellbeing else colors.categoryPersonal,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
