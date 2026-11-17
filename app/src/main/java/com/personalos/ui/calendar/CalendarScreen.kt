package com.personalos.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.SectionHeader
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.UiDateTimeFormatter

@Composable
fun CalendarRoute(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarScreen(
        state = state,
        onSelectDate = viewModel::selectDate,
        onShiftDate = viewModel::shiftDate,
        onSetViewMode = viewModel::setViewMode,
        onCreateTimeBlock = { title, startHm, endHm, taskId ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                startHm,
                java.time.ZoneId.systemDefault().id,
            )
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                endHm,
                java.time.ZoneId.systemDefault().id,
            )
            if (start != null && end != null && end > start) {
                viewModel.createTimeBlock(
                    title = title,
                    startAt = start,
                    endAt = end,
                    taskId = taskId,
                )
            }
        },
        onCompleteTimeBlock = viewModel::completeTimeBlock,
        onSkipTimeBlock = viewModel::skipTimeBlock,
        onCancelTimeBlock = viewModel::cancelTimeBlock,
        onRescheduleTimeBlock = { id, newDate, startHm, endHm ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(
                newDate,
                startHm,
                java.time.ZoneId.systemDefault().id,
            )
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(
                newDate,
                endHm,
                java.time.ZoneId.systemDefault().id,
            )
            if (start != null && end != null && end > start) {
                viewModel.rescheduleTimeBlock(id, newDate, start, end)
            }
        },
        onCreateEvent = { title, startHm, endHm, location ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                startHm,
                java.time.ZoneId.systemDefault().id,
            )
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                endHm,
                java.time.ZoneId.systemDefault().id,
            )
            if (start != null && end != null && end > start) {
                viewModel.createEvent(title = title, startAt = start, endAt = end, location = location)
            }
        },
        onCancelEvent = viewModel::cancelEvent,
        onRecordSpontaneousActivity = { name, minutes, category ->
            viewModel.recordSpontaneousActivity(name, minutes, category)
        },
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

@Composable
fun CalendarScreen(
    state: CalendarUiState,
    onSelectDate: (String) -> Unit,
    onShiftDate: (Long) -> Unit,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onCreateTimeBlock: (title: String, startHm: String, endHm: String, taskId: String?) -> Unit,
    onCompleteTimeBlock: (String) -> Unit,
    onSkipTimeBlock: (String) -> Unit,
    onCancelTimeBlock: (String) -> Unit,
    onRescheduleTimeBlock: (id: String, newDate: String, startHm: String, endHm: String) -> Unit,
    onCreateEvent: (title: String, startHm: String, endHm: String, location: String?) -> Unit,
    onCancelEvent: (String) -> Unit,
    onRecordSpontaneousActivity: (name: String, minutes: Long, category: String?) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    var showTimeBlockDialog by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var reschedulingBlock by remember { mutableStateOf<TimeBlock?>(null) }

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
                overline = stringResource(R.string.calendar_placeholder_subtitle),
                title = stringResource(R.string.nav_calendar),
            )
        }

        item {
            SegmentedPillRow(
                options = listOf(
                    CalendarViewMode.DAILY to "Daily",
                    CalendarViewMode.WEEKLY to "Weekly",
                ),
                selected = state.viewMode,
                onSelect = onSetViewMode,
            )
        }

        item {
            WeekStripSelector(
                selectedDate = state.selectedDate,
                weekDates = state.weekDates,
                onSelectDate = onSelectDate,
                onPreviousWeek = { onShiftDate(-7) },
                onNextWeek = { onShiftDate(7) },
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                SoftPrimaryButton(
                    text = "+ Block",
                    onClick = { showTimeBlockDialog = true },
                    modifier = Modifier.weight(1f),
                )
                SoftSecondaryButton(
                    text = "+ Event",
                    onClick = { showEventDialog = true },
                    modifier = Modifier.weight(1f),
                )
                SoftSecondaryButton(
                    text = "+ Activity",
                    onClick = { showActivityDialog = true },
                    modifier = Modifier.weight(1f),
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
        } else if (state.viewMode == CalendarViewMode.DAILY) {
            item {
                Text(
                    text = UiDateTimeFormatter.formatReadableDate(state.selectedDate),
                    style = typography.h3,
                    color = colors.textPrimary,
                )
            }

            item {
                Text(
                    text = "Planned TimeBlocks",
                    style = typography.label,
                    color = colors.textSecondary,
                )
            }
            if (state.timeBlocks.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No time blocks planned",
                        message = "Add a focused TimeBlock to structure part of your day without rigidity.",
                    )
                }
            } else {
                items(state.timeBlocks, key = { it.id }) { block ->
                    TimeBlockItemCard(
                        block = block,
                        onComplete = { onCompleteTimeBlock(block.id) },
                        onSkip = { onSkipTimeBlock(block.id) },
                        onCancel = { onCancelTimeBlock(block.id) },
                        onReschedule = { reschedulingBlock = block },
                    )
                }
            }

            item {
                Text(
                    text = "Events",
                    style = typography.label,
                    color = colors.textSecondary,
                )
            }
            if (state.events.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No events scheduled",
                        message = "Keep appointments and fixed commitments separate from tasks.",
                    )
                }
            } else {
                items(state.events, key = { it.id }) { event ->
                    EventItemCard(
                        event = event,
                        onCancel = { onCancelEvent(event.id) },
                    )
                }
            }

            item {
                Text(
                    text = "Actual Activities",
                    style = typography.label,
                    color = colors.textSecondary,
                )
            }
            if (state.actualActivities.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No activities logged yet",
                        message = "Completing a TimeBlock or recording a spontaneous activity appears here.",
                    )
                }
            } else {
                items(state.actualActivities, key = { it.id }) { activity ->
                    ActualActivityItemCard(activity = activity)
                }
            }
        } else {
            item {
                Text(
                    text = "Weekly Overview",
                    style = typography.h3,
                    color = colors.textPrimary,
                )
            }
            items(state.weekDates, key = { it }) { date ->
                val dayBlocks = state.weekTimeBlocksByDate[date].orEmpty()
                val dayEvents = state.weekEventsByDate[date].orEmpty()
                SoftMinimalCard(
                    containerColor = if (date == state.selectedDate) colors.elevatedSurface else colors.surface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectDate(date)
                                onSetViewMode(CalendarViewMode.DAILY)
                            },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                            Text(
                                text = UiDateTimeFormatter.formatReadableDate(date),
                                style = typography.h4,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "${dayBlocks.size} TimeBlocks · ${dayEvents.size} Events",
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                        SoftSecondaryButton(
                            text = "Open",
                            onClick = {
                                onSelectDate(date)
                                onSetViewMode(CalendarViewMode.DAILY)
                            },
                        )
                    }
                    dayBlocks.take(3).forEach { block ->
                        Text(
                            text = "• ${UiDateTimeFormatter.formatTimeRange(block.startAt, block.endAt, block.zoneId)}  ${block.title} (${block.status.name})",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }

    if (showTimeBlockDialog) {
        TimeBlockCreateDialog(
            availableTasks = state.availableTasks,
            onDismiss = { showTimeBlockDialog = false },
            onConfirm = { title, startHm, endHm, taskId ->
                onCreateTimeBlock(title, startHm, endHm, taskId)
                showTimeBlockDialog = false
            },
        )
    }

    reschedulingBlock?.let { block ->
        RescheduleDialog(
            block = block,
            onDismiss = { reschedulingBlock = null },
            onConfirm = { newDate, startHm, endHm ->
                onRescheduleTimeBlock(block.id, newDate, startHm, endHm)
                reschedulingBlock = null
            },
        )
    }

    if (showEventDialog) {
        EventCreateDialog(
            onDismiss = { showEventDialog = false },
            onConfirm = { title, startHm, endHm, location ->
                onCreateEvent(title, startHm, endHm, location)
                showEventDialog = false
            },
        )
    }

    if (showActivityDialog) {
        SpontaneousActivityDialog(
            onDismiss = { showActivityDialog = false },
            onConfirm = { name, minutes, category ->
                onRecordSpontaneousActivity(name, minutes, category)
                showActivityDialog = false
            },
        )
    }
}

@Composable
private fun WeekStripSelector(
    selectedDate: String,
    weekDates: List<String>,
    onSelectDate: (String) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    SoftMinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SoftSecondaryButton(text = "Prev", onClick = onPreviousWeek)
            Text(
                text = if (weekDates.isNotEmpty()) "${weekDates.first()} — ${weekDates.last()}" else selectedDate,
                style = typographyCaptionOrLabel(),
                color = colors.textSecondary,
            )
            SoftSecondaryButton(text = "Next", onClick = onNextWeek)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            weekDates.forEach { date ->
                val selected = date == selectedDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = PersonalOSTheme.dimensions.iconTouchTarget)
                        .clip(PersonalOSTheme.shapes.smallCard)
                        .background(if (selected) colors.textPrimary else colors.elevatedSurface)
                        .clickable { onSelectDate(date) }
                        .padding(vertical = spacing.space8),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    Text(
                        text = UiDateTimeFormatter.shortDayLabel(date),
                        style = PersonalOSTheme.typography.caption,
                        color = if (selected) colors.surface else colors.textSecondary,
                    )
                    Text(
                        text = UiDateTimeFormatter.dayOfMonth(date),
                        style = PersonalOSTheme.typography.label,
                        color = if (selected) colors.surface else colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun typographyCaptionOrLabel() = PersonalOSTheme.typography.caption

@Composable
private fun TimeBlockItemCard(
    block: TimeBlock,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
    onReschedule: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val statusColor = when (block.status) {
        TimeBlockStatus.PLANNED -> colors.elevatedSurface
        TimeBlockStatus.COMPLETED -> colors.categoryWellbeing
        TimeBlockStatus.SKIPPED -> colors.categoryPersonal
        TimeBlockStatus.CANCELLED -> colors.categoryNotes
    }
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
                    text = UiDateTimeFormatter.formatTimeRange(block.startAt, block.endAt, block.zoneId),
                    style = PersonalOSTheme.typography.caption,
                    color = colors.textSecondary,
                )
                Text(
                    text = block.title,
                    style = PersonalOSTheme.typography.h4,
                    color = colors.textPrimary,
                )
            }
            StatusBadge(text = block.status.name, backgroundColor = statusColor)
        }
        if (block.status != TimeBlockStatus.COMPLETED) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.space8),
            ) {
                if (block.status != TimeBlockStatus.CANCELLED) {
                    SoftPrimaryButton(
                        text = "Complete",
                        onClick = onComplete,
                    )
                    if (block.status == TimeBlockStatus.PLANNED) {
                        SoftSecondaryButton(text = "Skip", onClick = onSkip)
                        SoftSecondaryButton(text = "Cancel", onClick = onCancel)
                    }
                }
                SoftSecondaryButton(text = "Reschedule", onClick = onReschedule)
            }
        }
    }
}

@Composable
private fun EventItemCard(
    event: Event,
    onCancel: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    SoftMinimalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PersonalOSTheme.spacing.space4),
            ) {
                Text(
                    text = UiDateTimeFormatter.formatTimeRange(event.startAt, event.endAt, event.zoneId),
                    style = PersonalOSTheme.typography.caption,
                    color = colors.textSecondary,
                )
                Text(
                    text = event.title,
                    style = PersonalOSTheme.typography.h4,
                    color = colors.textPrimary,
                )
                event.location?.let { loc ->
                    Text(text = loc, style = PersonalOSTheme.typography.caption, color = colors.textSecondary)
                }
            }
            StatusBadge(
                text = event.status.name,
                backgroundColor = if (event.status == EventStatus.SCHEDULED) colors.categoryLearning else colors.categoryNotes,
            )
        }
        if (event.status == EventStatus.SCHEDULED) {
            SoftSecondaryButton(text = "Cancel Event", onClick = onCancel)
        }
    }
}

@Composable
private fun ActualActivityItemCard(activity: ActualActivity) {
    val colors = PersonalOSTheme.colors
    SoftMinimalCard(containerColor = colors.elevatedSurface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(PersonalOSTheme.spacing.space4),
            ) {
                Text(
                    text = activity.name,
                    style = PersonalOSTheme.typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${activity.durationMinutes} min",
                    style = PersonalOSTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            StatusBadge(
                text = if (activity.timeBlockId != null) "From Block" else "Spontaneous",
                backgroundColor = colors.categoryWellbeing,
            )
        }
    }
}

@Composable
private fun TimeBlockCreateDialog(
    availableTasks: List<com.personalos.domain.model.Task>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, startHm: String, endHm: String, taskId: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var startHm by remember { mutableStateOf("09:00") }
    var endHm by remember { mutableStateOf("10:00") }
    var selectedTaskId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New TimeBlock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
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
                if (availableTasks.isNotEmpty()) {
                    Text(text = "Optional Task link:", style = PersonalOSTheme.typography.caption)
                    availableTasks.take(3).forEach { task ->
                        val isSelected = selectedTaskId == task.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedTaskId = if (isSelected) null else task.id
                                    if (title.isBlank()) title = task.title
                                },
                            shape = PersonalOSTheme.shapes.smallCard,
                            color = if (isSelected) PersonalOSTheme.colors.elevatedSurface else Color.Transparent,
                            border = BorderStroke(1.dp, PersonalOSTheme.colors.border),
                        ) {
                            Text(
                                text = task.title,
                                style = PersonalOSTheme.typography.caption,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, startHm, endHm, selectedTaskId) },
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
private fun RescheduleDialog(
    block: TimeBlock,
    onDismiss: () -> Unit,
    onConfirm: (newDate: String, startHm: String, endHm: String) -> Unit,
) {
    var date by remember { mutableStateOf(block.date) }
    var startHm by remember { mutableStateOf("14:00") }
    var endHm by remember { mutableStateOf("15:00") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reschedule TimeBlock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            TextButton(onClick = { onConfirm(date, startHm, endHm) }) { Text("Reschedule") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EventCreateDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, startHm: String, endHm: String, location: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var startHm by remember { mutableStateOf("11:00") }
    var endHm by remember { mutableStateOf("12:00") }
    var location by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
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
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (optional)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(title, startHm, endHm, location.ifBlank { null }) },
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
private fun SpontaneousActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, minutes: Long, category: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var minutesText by remember { mutableStateOf("30") }
    var category by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Spontaneous Activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Activity Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    label = { Text("Duration (minutes)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (optional)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            val mins = minutesText.trim().toLongOrNull() ?: 0L
            TextButton(
                onClick = { onConfirm(name, mins, category.ifBlank { null }) },
                enabled = name.isNotBlank() && mins > 0L,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
