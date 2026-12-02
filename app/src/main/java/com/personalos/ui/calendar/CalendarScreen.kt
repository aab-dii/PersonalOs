package com.personalos.ui.calendar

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.ui.components.ActivityCardTone
import com.personalos.ui.components.ActualActivityDetailAndFormDialog
import com.personalos.ui.components.AddScheduleFullScreenSheet
import com.personalos.ui.components.AddScheduleMode
import com.personalos.ui.components.BottomHintBar
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.EnrichedActivityCard
import com.personalos.ui.components.EventDetailAndFormDialog
import com.personalos.ui.components.FeedbackBanner
import com.personalos.ui.components.FeedbackTone
import com.personalos.ui.components.GradientHeroCard
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.TimeBlockDetailDialog
import com.personalos.ui.components.TimeTileContent
import com.personalos.ui.components.UiDateTimeFormatter
import com.personalos.ui.components.activityToneColorsFor
import com.personalos.ui.components.v2OnPrimaryAccentColor
import com.personalos.ui.components.v2PrimaryAccentColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CalendarRoute(
    onShowBottomBar: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onSelectDate = viewModel::selectDate,
        onShiftDate = viewModel::shiftDate,
        onSetViewMode = viewModel::setViewMode,
        onSetDailyFilter = viewModel::setDailyFilter,
        onCreateTimeBlock = { title, date, startHm, endHm, taskId, note, lifeDomainId, inheritIfUnspecified ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.createTimeBlock(
                    title = title,
                    startAt = start,
                    endAt = end,
                    date = date,
                    taskId = taskId,
                    note = note,
                    lifeDomainId = lifeDomainId,
                    inheritLifeDomainIfUnspecified = inheritIfUnspecified,
                )
            }
        },
        onUpdateTimeBlock = viewModel::updateTimeBlock,
        onDeleteTimeBlock = viewModel::deleteTimeBlock,
        onCreateTimeBlockSeries = viewModel::createTimeBlockSeries,
        onUpdateTimeBlockSeriesFromPivot = viewModel::updateTimeBlockSeriesFromPivot,
        onDeleteUpcomingInSeries = viewModel::deleteUpcomingPlannedInSeries,
        onDeleteAllInSeries = viewModel::deleteAllPlannedInSeries,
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
        onCreateEvent = { title, date, startHm, endHm, location, note ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.createEvent(
                    title = title,
                    startAt = start,
                    endAt = end,
                    date = date,
                    location = location,
                    note = note,
                )
            }
        },
        onUpdateEvent = viewModel::updateEvent,
        onCancelEvent = viewModel::cancelEvent,
        onRecordSpontaneousActivity = { name, minutes, category, note, lifeDomainId ->
            viewModel.recordSpontaneousActivity(name, minutes, category, note, lifeDomainId)
        },
        onUpdateActualActivity = viewModel::updateActualActivity,
        onDeleteActualActivity = viewModel::deleteActualActivity,
        onClearMessages = viewModel::clearMessages,
        onShowBottomBar = onShowBottomBar,
        modifier = modifier,
    )
}

private sealed interface DailyTimelineEntry {
    val sortKey: Long

    data class BlockEntry(val block: TimeBlock) : DailyTimelineEntry {
        override val sortKey: Long get() = block.startAt
    }

    data class EventEntry(val event: Event) : DailyTimelineEntry {
        override val sortKey: Long get() = event.startAt
    }

    data class ActualEntry(val activity: ActualActivity) : DailyTimelineEntry {
        override val sortKey: Long get() = activity.startAt ?: activity.createdAt
    }
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onSelectDate: (String) -> Unit,
    onShiftDate: (Long) -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onCreateTimeBlock: (title: String, date: String, startHm: String, endHm: String, taskId: String?, note: String?, lifeDomainId: String?, inheritIfUnspecified: Boolean) -> Unit,
    onCompleteTimeBlock: (String) -> Unit,
    onSkipTimeBlock: (String) -> Unit,
    onCancelTimeBlock: (String) -> Unit,
    onRescheduleTimeBlock: (id: String, newDate: String, startHm: String, endHm: String) -> Unit,
    onCreateEvent: (title: String, date: String, startHm: String, endHm: String, location: String?, note: String?) -> Unit,
    onCancelEvent: (String) -> Unit,
    onRecordSpontaneousActivity: (name: String, minutes: Long, category: String?, note: String?, lifeDomainId: String?) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
    onSetDailyFilter: (CalendarDailyFilter) -> Unit = {},
    onUpdateTimeBlock: (TimeBlock) -> Unit = {},
    onDeleteTimeBlock: (String) -> Unit = {},
    onCreateTimeBlockSeries: (
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        recurrence: com.personalos.domain.model.RecurrencePattern,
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
        recurrence: com.personalos.domain.model.RecurrencePattern,
        recurrenceDays: String?,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteUpcomingInSeries: (seriesId: String, pivotDate: String) -> Unit = { _, _ -> },
    onDeleteAllInSeries: (seriesId: String) -> Unit = {},
    onUpdateEvent: (Event) -> Unit = {},
    onUpdateActualActivity: (ActualActivity) -> Unit = {},
    onDeleteActualActivity: (String) -> Unit = {},
    onShowBottomBar: (Boolean) -> Unit = {},
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    val activeDate = state.selectedDate.ifBlank { LocalDate.now().toString() }

    var scheduleModalInitialMode by remember { mutableStateOf<AddScheduleMode?>(null) }

    LaunchedEffect(scheduleModalInitialMode) {
        onShowBottomBar(scheduleModalInitialMode == null)
    }
    DisposableEffect(Unit) {
        onDispose { onShowBottomBar(true) }
    }
    var selectedBlockId by remember { mutableStateOf<String?>(null) }
    var selectedEventId by remember { mutableStateOf<String?>(null) }
    var selectedActivityId by remember { mutableStateOf<String?>(null) }

    val tasksById = remember(state.availableTasks) { state.availableTasks.associateBy { it.id } }

    val dailyTimelineEntries = remember(
        state.timeBlocks,
        state.events,
        state.actualActivities,
        state.dailyFilter,
    ) {
        val list = mutableListOf<DailyTimelineEntry>()
        when (state.dailyFilter) {
            CalendarDailyFilter.ALL -> {
                state.timeBlocks.forEach { list += DailyTimelineEntry.BlockEntry(it) }
                state.events.forEach { list += DailyTimelineEntry.EventEntry(it) }
                // Only include spontaneous ActualActivities in ALL so completed TimeBlocks aren't shown twice
                state.actualActivities
                    .filter { it.timeBlockId == null }
                    .forEach { list += DailyTimelineEntry.ActualEntry(it) }
            }
            CalendarDailyFilter.TIME_BLOCKS -> {
                state.timeBlocks.forEach { list += DailyTimelineEntry.BlockEntry(it) }
            }
            CalendarDailyFilter.EVENTS -> {
                state.events.forEach { list += DailyTimelineEntry.EventEntry(it) }
            }
            CalendarDailyFilter.ACTUAL -> {
                state.actualActivities.forEach { list += DailyTimelineEntry.ActualEntry(it) }
            }
        }
        list.sortedBy { it.sortKey }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush),
        contentPadding = PaddingValues(bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = spacing.pageHorizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val overlineText = if (state.viewMode == CalendarViewMode.DAILY) {
                        runCatching {
                            LocalDate.parse(activeDate)
                                .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH))
                                .uppercase(Locale.ENGLISH)
                        }.getOrDefault(activeDate)
                    } else {
                        if (state.weekDates.size >= 2) {
                            "${UiDateTimeFormatter.shortMonthDay(state.weekDates.first()).uppercase()} - " +
                                "${UiDateTimeFormatter.shortMonthDay(state.weekDates.last()).uppercase()} " +
                                LocalDate.parse(state.weekDates.last()).year
                        } else {
                            "WEEKLY RHYTHM"
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "<",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            modifier = Modifier.clickable { onShiftDate(-7) },
                        )
                        Text(
                            text = overlineText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                        )
                        Text(
                            text = ">",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            modifier = Modifier.clickable { onShiftDate(7) },
                        )
                    }
                    Text(
                        text = if (state.viewMode == CalendarViewMode.DAILY) "Schedule" else "Weekly Rhythm",
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                }

                // Compact top-right Daily / Weekly pill toggle matching FigCraft 02 & 03
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier
                            .selectableGroup()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            CalendarViewMode.DAILY to "Daily",
                            CalendarViewMode.WEEKLY to "Weekly",
                        ).forEach { (mode, label) ->
                            val selected = state.viewMode == mode
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (selected) primaryAccent else Color.Transparent)
                                    .selectable(
                                        selected = selected,
                                        role = Role.Tab,
                                        onClick = { onSetViewMode(mode) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) onPrimaryAccent else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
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
                    com.personalos.ui.components.SkeletonLoadingCard()
                    com.personalos.ui.components.SkeletonLoadingCard()
                }
            }
        } else if (state.viewMode == CalendarViewMode.DAILY) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // 7 Individual Stadium Date Pills matching D2_02_Calendar / 02_Calendar_Daily
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        state.weekDates.forEach { date ->
                            val isSelected = date == state.selectedDate
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onSelectDate(date) },
                                shape = RoundedCornerShape(22.dp),
                                color = colors.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) primaryAccent else colors.border,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                ) {
                                    Text(
                                        text = UiDateTimeFormatter.shortDayLabel(date),
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(primaryAccent),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = UiDateTimeFormatter.dayOfMonth(date),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = onPrimaryAccent,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = UiDateTimeFormatter.dayOfMonth(date),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4 Schedule Filter Chips matching D2_02_Calendar / 02_Calendar_Daily
                    val activeFilterBg = if (colors.isNight) primaryAccent else Color(0xFF263746)
                    val activeFilterFg = if (colors.isNight) onPrimaryAccent else Color.White
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(
                            CalendarDailyFilter.ALL to "All",
                            CalendarDailyFilter.TIME_BLOCKS to "TimeBlocks",
                            CalendarDailyFilter.EVENTS to "Events",
                            CalendarDailyFilter.ACTUAL to "Actual",
                        ).forEach { (filter, label) ->
                            val isSelected = state.dailyFilter == filter
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(15.dp))
                                    .clickable { onSetDailyFilter(filter) },
                                shape = RoundedCornerShape(15.dp),
                                color = if (isSelected) activeFilterBg else colors.surface,
                                border = if (isSelected) null else BorderStroke(1.dp, colors.border),
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) activeFilterFg else colors.textPrimary,
                                    modifier = Modifier.padding(
                                        horizontal = if (filter == CalendarDailyFilter.ALL) 16.dp else 13.dp,
                                        vertical = 6.dp,
                                    ),
                                )
                            }
                        }
                    }

                    // Action Header Bar: WED, 18 NOV · N ITEMS | Log Past | + Schedule
                    val dateBanner = runCatching {
                        LocalDate.parse(activeDate)
                            .format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH))
                            .uppercase(Locale.ENGLISH)
                    }.getOrDefault(activeDate)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "$dateBanner · ${dailyTimelineEntries.size} ITEMS",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { scheduleModalInitialMode = AddScheduleMode.LOG_ACTIVITY },
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Text(
                                    text = "Log Past",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { scheduleModalInitialMode = AddScheduleMode.FOCUS_BLOCK },
                                shape = RoundedCornerShape(14.dp),
                                color = primaryAccent,
                            ) {
                                Text(
                                    text = "+ Schedule",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onPrimaryAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (dailyTimelineEntries.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                        EmptySectionCard(
                            title = "A calm, open day",
                            message = "Nothing scheduled in this filter yet. Tap + Schedule or Log Past when ready.",
                            actionLabel = "+ Schedule",
                            onAction = { scheduleModalInitialMode = AddScheduleMode.FOCUS_BLOCK },
                        )
                    }
                }
            } else {
                items(
                    items = dailyTimelineEntries,
                    key = { entry ->
                        when (entry) {
                            is DailyTimelineEntry.BlockEntry -> "blk-${entry.block.id}"
                            is DailyTimelineEntry.EventEntry -> "evt-${entry.event.id}"
                            is DailyTimelineEntry.ActualEntry -> "act-${entry.activity.id}"
                        }
                    },
                ) { entry ->
                    Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                        when (entry) {
                            is DailyTimelineEntry.BlockEntry -> {
                                val block = entry.block
                                val startHm = UiDateTimeFormatter.formatEpochToHourMinute(block.startAt, block.zoneId)
                                val endHm = UiDateTimeFormatter.formatEpochToHourMinute(block.endAt, block.zoneId)
                                val durMins = max(1L, block.durationMinutes)
                                val isDone = block.status == TimeBlockStatus.COMPLETED
                                val isPlanned = block.status == TimeBlockStatus.PLANNED
                                val isOngoing = isBlockOngoing(block.startAt, block.endAt)
                                val linkedTask = block.taskId?.let { tasksById[it]?.title }
                                val domainName = block.lifeDomainId?.let { dId -> state.lifeDomains.find { it.id == dId }?.name }
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.TimeRange(startHm, endHm, "$durMins min"),
                                    tone = when (block.status) {
                                        TimeBlockStatus.COMPLETED -> ActivityCardTone.MINT
                                        TimeBlockStatus.SKIPPED, TimeBlockStatus.CANCELLED -> ActivityCardTone.AMBER
                                        TimeBlockStatus.PLANNED -> ActivityCardTone.BLUE
                                    },
                                    title = block.title,
                                    subtitle = block.note?.ifBlank { null } ?: linkedTask ?: "Planned focus session",
                                    categoryLabel = when {
                                        isDone -> "Focus Block"
                                        isPlanned && isOngoing -> "Active Now"
                                        isPlanned -> "Focus Block"
                                        else -> block.status.name.lowercase().replaceFirstChar { it.uppercase() }
                                    },
                                    contextDetail = domainName ?: if (linkedTask != null) "Task Linked" else block.status.name.lowercase().replaceFirstChar { it.uppercase() },
                                    isActiveHighlighted = isPlanned && isOngoing,
                                    statusBadge = when (block.status) {
                                        TimeBlockStatus.COMPLETED -> "Done ✓"
                                        TimeBlockStatus.SKIPPED -> "Skipped"
                                        TimeBlockStatus.CANCELLED -> "Cancelled"
                                        TimeBlockStatus.PLANNED -> formatCountdownBadge(block.startAt, block.endAt)
                                    },
                                    actionLabel = if (isPlanned) "✓ Complete" else null,
                                    onActionClick = if (isPlanned) {
                                        { onCompleteTimeBlock(block.id) }
                                    } else {
                                        null
                                    },
                                    onCardClick = { selectedBlockId = block.id },
                                )
                            }
                            is DailyTimelineEntry.EventEntry -> {
                                val ev = entry.event
                                val startHm = UiDateTimeFormatter.formatEpochToHourMinute(ev.startAt, ev.zoneId)
                                val endHm = UiDateTimeFormatter.formatEpochToHourMinute(ev.endAt, ev.zoneId)
                                val durMins = max(1L, (ev.endAt - ev.startAt) / 60_000L)
                                EnrichedActivityCard(
                                    timeTile = TimeTileContent.TimeRange(startHm, endHm, "$durMins min"),
                                    tone = if (ev.status == EventStatus.CANCELLED) ActivityCardTone.AMBER else ActivityCardTone.PURPLE,
                                    title = ev.title,
                                    subtitle = ev.note?.ifBlank { null } ?: ev.location ?: "Calendar appointment",
                                    categoryLabel = "Event",
                                    contextDetail = ev.location ?: ev.status.name.lowercase().replaceFirstChar { it.uppercase() },
                                    statusBadge = if (ev.status == EventStatus.CANCELLED) "Cancelled" else formatCountdownBadge(ev.startAt, ev.endAt),
                                    onCardClick = { selectedEventId = ev.id },
                                )
                            }
                            is DailyTimelineEntry.ActualEntry -> {
                                val act = entry.activity
                                val startEpoch = act.startAt
                                val endEpoch = act.endAt
                                val durMins = max(1L, act.durationMinutes)
                                val timeTile = if (startEpoch != null && endEpoch != null) {
                                    TimeTileContent.TimeRange(
                                        UiDateTimeFormatter.formatEpochToHourMinute(startEpoch, act.zoneId),
                                        UiDateTimeFormatter.formatEpochToHourMinute(endEpoch, act.zoneId),
                                        "$durMins min",
                                    )
                                } else {
                                    TimeTileContent.DueDate(
                                        UiDateTimeFormatter.formatEpochToHourMinute(act.createdAt, act.zoneId),
                                        "$durMins min",
                                    )
                                }
                                EnrichedActivityCard(
                                    timeTile = timeTile,
                                    tone = ActivityCardTone.AMBER,
                                    title = act.name,
                                    subtitle = act.note?.ifBlank { null } ?: act.category ?: "Recorded completed session",
                                    categoryLabel = "Actual · Logged",
                                    contextDetail = act.lifeDomainId?.let { dId -> state.lifeDomains.find { it.id == dId }?.name }
                                        ?: if (act.timeBlockId != null) "From Block" else "Spontaneous",
                                    statusBadge = "Logged",
                                    onCardClick = { selectedActivityId = act.id },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                    BottomHintBar("Tap any card to Edit, Reschedule, or Delete in Detail view")
                }
            }
        } else {
            // 03_Calendar_Weekly
            val allBlocks = state.weekTimeBlocksByDate.values.flatten()
            val plannedCount = allBlocks.size
            val completedCount = allBlocks.count { it.status == TimeBlockStatus.COMPLETED }
            val totalLoggedMins = state.weekActualMinutesByDate.values.sum()
            val totalFocusDisplay = if (totalLoggedMins >= 60L) {
                val hrs = totalLoggedMins / 60f
                String.format(Locale.ENGLISH, "%.1fh", hrs)
            } else {
                "${totalLoggedMins}m"
            }

            item {
                Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                    WeeklySummaryMetricTilesCard(
                        plannedBlocks = plannedCount,
                        completedBlocks = completedCount,
                        focusedTimeLabel = totalFocusDisplay,
                    )
                }
            }

            item {
                Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                    DailyFocusLoadCard(
                        weekDates = state.weekDates,
                        selectedDate = state.selectedDate,
                        weekBlocksByDate = state.weekTimeBlocksByDate,
                        weekActualMinutesByDate = state.weekActualMinutesByDate,
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "WEEK AT A GLANCE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAccent,
                    )
                    SoftMinimalCard {
                        val today = LocalDate.now().toString()
                        state.weekDates.forEachIndexed { idx, date ->
                            val dayBlocks = state.weekTimeBlocksByDate[date].orEmpty()
                            val dayEvents = state.weekEventsByDate[date].orEmpty()
                            val dayDone = dayBlocks.count { it.status == TimeBlockStatus.COMPLETED }
                            val isToday = date == today
                            val dayTitle = runCatching {
                                val parsed = LocalDate.parse(date)
                                val base = parsed.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
                                if (isToday) "$base (Today)" else base
                            }.getOrDefault(date)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectDate(date)
                                        onSetViewMode(CalendarViewMode.DAILY)
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = dayTitle,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) primaryAccent else colors.textPrimary,
                                    )
                                    Text(
                                        text = "${dayBlocks.size} Focus Blocks · ${dayEvents.size} Events",
                                        fontSize = 10.5.sp,
                                        color = colors.textSecondary,
                                    )
                                }
                                val (badgeText, badgeTone) = when {
                                    dayBlocks.isNotEmpty() && dayDone == dayBlocks.size -> "100% ✓" to ActivityCardTone.MINT
                                    dayDone > 0 && dayBlocks.isNotEmpty() -> "${(dayDone * 100 / dayBlocks.size)}% ✓" to ActivityCardTone.MINT
                                    isToday -> "Today" to ActivityCardTone.BLUE
                                    else -> "Planned" to ActivityCardTone.AMBER
                                }
                                val toneColors = activityToneColorsFor(badgeTone)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(toneColors.tileBackground)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = badgeText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = toneColors.primaryText,
                                    )
                                }
                            }
                            if (idx < state.weekDates.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }

    scheduleModalInitialMode?.let { mode ->
        AddScheduleFullScreenSheet(
            defaultDate = activeDate,
            initialMode = mode,
            availableTasks = state.availableTasks,
            availableDomains = state.lifeDomains,
            onDismiss = { scheduleModalInitialMode = null },
            onCreateTimeBlock = { title, date, startHm, endHm, taskId, note, recurrence, recurrenceDays, lifeDomainId, inheritIfUnspecified ->
                onCreateTimeBlockSeries(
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
            onCreateEvent = onCreateEvent,
            onRecordActivity = { name, mins, category, note, lifeDomainId ->
                onRecordSpontaneousActivity(name, mins, category, note, lifeDomainId)
            },
        )
    }

    selectedBlockId?.let { id ->
        val block = state.timeBlocks.find { it.id == id }
            ?: state.weekTimeBlocksByDate.values.flatten().find { it.id == id }
        if (block != null) {
            TimeBlockDetailDialog(
                block = block,
                linkedTaskTitle = block.taskId?.let { tasksById[it]?.title },
                availableTasks = state.availableTasks,
                availableDomains = state.lifeDomains,
                onDismiss = { selectedBlockId = null },
                onComplete = { onCompleteTimeBlock(block.id) },
                onSkip = { onSkipTimeBlock(block.id) },
                onCancel = { onCancelTimeBlock(block.id) },
                onReschedule = { newDate, startHm, endHm ->
                    onRescheduleTimeBlock(block.id, newDate, startHm, endHm)
                },
                onSaveEdit = { edited -> onUpdateTimeBlock(edited) },
                onDelete = {
                    onDeleteTimeBlock(block.id)
                    selectedBlockId = null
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
                    selectedBlockId = null
                },
                onDeleteUpcomingInSeries = {
                    block.seriesId?.let { sId ->
                        onDeleteUpcomingInSeries(sId, block.seriesOccurrenceDate ?: block.date)
                    }
                    selectedBlockId = null
                },
                onDeleteAllInSeries = {
                    block.seriesId?.let { sId ->
                        onDeleteAllInSeries(sId)
                    }
                    selectedBlockId = null
                },
            )
        }
    }

    selectedEventId?.let { id ->
        val event = state.events.find { it.id == id }
        if (event != null) {
            EventDetailAndFormDialog(
                event = event,
                defaultDate = event.date,
                onDismiss = { selectedEventId = null },
                onSave = { newTitle, newDate, startHm, endHm, location, note ->
                    val s = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, startHm, event.zoneId)
                    val e = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, endHm, event.zoneId)
                    if (s != null && e != null && e > s) {
                        onUpdateEvent(
                            event.copy(
                                title = newTitle,
                                date = newDate,
                                startAt = s,
                                endAt = e,
                                location = location,
                                note = note,
                            ),
                        )
                        selectedEventId = null
                    }
                },
                onCancelEvent = {
                    onCancelEvent(event.id)
                    selectedEventId = null
                },
            )
        }
    }

    selectedActivityId?.let { id ->
        val activity = state.actualActivities.find { it.id == id }
        if (activity != null) {
            ActualActivityDetailAndFormDialog(
                activity = activity,
                availableDomains = state.lifeDomains,
                onDismiss = { selectedActivityId = null },
                onSave = { name, mins, category, note ->
                    onUpdateActualActivity(
                        activity.copy(
                            name = name,
                            durationMillis = mins * 60_000L,
                            category = category,
                            note = note,
                        ),
                    )
                    selectedActivityId = null
                },
                onDelete = {
                    onDeleteActualActivity(activity.id)
                    selectedActivityId = null
                },
            )
        }
    }
}

@Composable
private fun WeeklySummaryMetricTilesCard(
    plannedBlocks: Int,
    completedBlocks: Int,
    focusedTimeLabel: String,
) {
    val colors = PersonalOSTheme.colors
    val tileBg = if (colors.isNight) Color(0xFF182735) else Color(0xFF215A8C)
    val tileText = Color.White
    val tileSub = Color.White.copy(alpha = 0.78f)

    GradientHeroCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple("$plannedBlocks", "Planned Blocks", tileText),
                Triple("$completedBlocks", "Completed", Color(0xFFA9DCC8)),
                Triple(focusedTimeLabel, "Focused Time", tileText),
            ).forEach { (value, label, valueColor) ->
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = tileBg,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = value,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = valueColor,
                            maxLines = 1,
                        )
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            color = tileSub,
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
private fun DailyFocusLoadCard(
    weekDates: List<String>,
    selectedDate: String,
    weekBlocksByDate: Map<String, List<TimeBlock>>,
    weekActualMinutesByDate: Map<String, Long>,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val valuesByDate = weekDates.map { date ->
        val actualMins = weekActualMinutesByDate[date] ?: 0L
        val plannedMins = weekBlocksByDate[date].orEmpty().sumOf { it.durationMinutes }
        date to maxOf(actualMins, plannedMins).coerceAtLeast(0L)
    }
    val totalMins = valuesByDate.sumOf { it.second }
    val avgHours = (totalMins / 7f) / 60f
    val maxVal = (valuesByDate.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(60L)

    SoftMinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "DAILY FOCUS LOAD",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = primaryAccent,
            )
            Text(
                text = String.format(Locale.ENGLISH, "Avg %.1fh / day", avgHours),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textSecondary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            valuesByDate.forEachIndexed { idx, (date, mins) ->
                val isSelected = date == selectedDate
                val fraction = if (mins > 0L) (mins.toFloat() / maxVal.toFloat()).coerceIn(0.16f, 1f) else 0.14f
                val barColor = when {
                    isSelected -> primaryAccent
                    idx >= 5 -> colors.categoryWellbeing
                    else -> if (colors.isNight) Color(0xFF334C63) else Color(0xFFD5E6F3)
                }
                val topLabel = if (mins >= 60L) {
                    String.format(Locale.ENGLISH, "%.1fh", mins / 60f)
                } else {
                    "${mins}m"
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = topLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) primaryAccent else colors.textSecondary,
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(58.dp * fraction)
                            .clip(RoundedCornerShape(8.dp))
                            .background(barColor),
                    )
                    Text(
                        text = UiDateTimeFormatter.shortDayLabel(date),
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) primaryAccent else colors.textSecondary,
                    )
                }
            }
        }
    }
}

private fun isBlockOngoing(startAt: Long, endAt: Long): Boolean {
    val now = Instant.now().toEpochMilli()
    return now in startAt..endAt
}

private fun formatCountdownBadge(startAt: Long, endAt: Long): String {
    val now = Instant.now().toEpochMilli()
    if (now in startAt..endAt) return "Now"
    val diffMins = (startAt - now) / 60_000L
    return when {
        diffMins < 0L -> "Scheduled"
        diffMins < 60L -> "In ${diffMins}m"
        else -> "In ${diffMins / 60L}h"
    }
}
