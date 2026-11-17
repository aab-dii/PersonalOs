package com.personalos.ui.home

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
import androidx.compose.material3.LinearProgressIndicator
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
import com.personalos.domain.model.DailyRecapSummary
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.SectionHeader
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.UiDateTimeFormatter
import java.time.ZoneId

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onCompleteTimeBlock = viewModel::completeTimeBlock,
        onSkipTimeBlock = viewModel::skipTimeBlock,
        onToggleBinaryHabit = viewModel::quickToggleBinaryHabit,
        onQuickCreateTimeBlock = { title, startHm, endHm ->
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                startHm,
                ZoneId.systemDefault().id,
            )
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(
                state.selectedDate,
                endHm,
                ZoneId.systemDefault().id,
            )
            if (start != null && end != null && end > start) {
                viewModel.quickCreateTimeBlock(title, start, end)
            }
        },
        onQuickRecordActivity = viewModel::quickRecordActivity,
        onQuickCreateTask = viewModel::quickCreateTask,
        onSetRecapVisible = viewModel::setRecapVisible,
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onCompleteTimeBlock: (String) -> Unit,
    onSkipTimeBlock: (String) -> Unit,
    onToggleBinaryHabit: (String) -> Unit,
    onQuickCreateTimeBlock: (title: String, startHm: String, endHm: String) -> Unit,
    onQuickRecordActivity: (name: String, minutes: Long) -> Unit,
    onQuickCreateTask: (title: String, priority: TaskPriority) -> Unit,
    onSetRecapVisible: (Boolean) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    var showQuickBlockDialog by remember { mutableStateOf(false) }
    var showQuickActivityDialog by remember { mutableStateOf(false) }
    var showQuickTaskDialog by remember { mutableStateOf(false) }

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
                overline = stringResource(R.string.home_placeholder_subtitle),
                title = stringResource(R.string.nav_home),
                trailing = {
                    SoftSecondaryButton(
                        text = "Daily Recap",
                        onClick = { onSetRecapVisible(true) },
                    )
                },
            )
        }

        state.errorMessage?.let { err ->
            item {
                SoftMinimalCard(containerColor = colors.categoryNotes) {
                    Text(text = err, style = typography.body, color = colors.textPrimary)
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
        } else {
            state.recap?.let { recap ->
                item {
                    TodayProgressCard(recap = recap)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftPrimaryButton(
                        text = "+ Block",
                        onClick = { showQuickBlockDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "+ Activity",
                        onClick = { showQuickActivityDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "+ Task",
                        onClick = { showQuickTaskDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Text(
                    text = "Today's Schedule",
                    style = typography.label,
                    color = colors.textSecondary,
                )
            }
            if (state.upcomingBlocks.isEmpty() && state.scheduledEvents.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "A calm, open day",
                        message = "No TimeBlocks or Events scheduled for ${state.selectedDate} yet.",
                    )
                }
            } else {
                items(state.upcomingBlocks, key = { "tb-${it.id}" }) { block ->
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
                                    text = UiDateTimeFormatter.formatTimeRange(
                                        block.startAt,
                                        block.endAt,
                                        block.zoneId,
                                    ),
                                    style = typography.caption,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = block.title,
                                    style = typography.h4,
                                    color = colors.textPrimary,
                                )
                            }
                            StatusBadge(
                                text = block.status.name,
                                backgroundColor = if (block.status == TimeBlockStatus.COMPLETED) {
                                    colors.categoryWellbeing
                                } else {
                                    colors.elevatedSurface
                                },
                            )
                        }
                        if (block.status == TimeBlockStatus.PLANNED) {
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                                SoftPrimaryButton(
                                    text = "Complete",
                                    onClick = { onCompleteTimeBlock(block.id) },
                                )
                                SoftSecondaryButton(
                                    text = "Skip",
                                    onClick = { onSkipTimeBlock(block.id) },
                                )
                            }
                        }
                    }
                }
                items(state.scheduledEvents, key = { "ev-${it.id}" }) { event ->
                    SoftMinimalCard(containerColor = colors.elevatedSurface) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                                Text(
                                    text = UiDateTimeFormatter.formatTimeRange(
                                        event.startAt,
                                        event.endAt,
                                        event.zoneId,
                                    ),
                                    style = typography.caption,
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = event.title,
                                    style = typography.h4,
                                    color = colors.textPrimary,
                                )
                            }
                            StatusBadge(text = "Event", backgroundColor = colors.categoryLearning)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Habit Summary",
                    style = typography.label,
                    color = colors.textSecondary,
                )
            }
            if (state.activeHabits.isEmpty()) {
                item {
                    EmptySectionCard(
                        title = "No habits yet",
                        message = "Add habits in Growth to check in calmly each day.",
                    )
                }
            } else {
                items(state.activeHabits, key = { "hab-${it.id}" }) { habit ->
                    val log = state.habitLogsByHabitId[habit.id]
                    val completed = log?.isCompleted == true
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
                                    text = habit.name,
                                    style = typography.h4,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "${habit.frequency.name} · ${habit.trackingType.name}",
                                    style = typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                            if (habit.trackingType == HabitTrackingType.BINARY) {
                                SoftSecondaryButton(
                                    text = if (completed) "Done" else "Mark Done",
                                    onClick = { onToggleBinaryHabit(habit.id) },
                                )
                            } else {
                                StatusBadge(
                                    text = if (completed) "Done" else "${log?.recordedValue ?: 0.0}",
                                    backgroundColor = if (completed) colors.categoryWellbeing else colors.elevatedSurface,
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
            onDismiss = { onSetRecapVisible(false) },
        )
    }

    if (showQuickBlockDialog) {
        QuickTimeBlockDialog(
            onDismiss = { showQuickBlockDialog = false },
            onConfirm = { title, startHm, endHm ->
                onQuickCreateTimeBlock(title, startHm, endHm)
                showQuickBlockDialog = false
            },
        )
    }

    if (showQuickActivityDialog) {
        QuickActivityDialog(
            onDismiss = { showQuickActivityDialog = false },
            onConfirm = { name, mins ->
                onQuickRecordActivity(name, mins)
                showQuickActivityDialog = false
            },
        )
    }

    if (showQuickTaskDialog) {
        QuickTaskDialog(
            onDismiss = { showQuickTaskDialog = false },
            onConfirm = { title ->
                onQuickCreateTask(title, TaskPriority.MEDIUM)
                showQuickTaskDialog = false
            },
        )
    }
}

@Composable
private fun TodayProgressCard(recap: DailyRecapSummary) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    val progress = if (recap.plannedBlockCount > 0) {
        recap.completedBlockCount.toFloat() / recap.plannedBlockCount.toFloat()
    } else {
        0f
    }

    SoftMinimalCard(containerColor = colors.surface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
                Text(
                    text = "Today's Progress",
                    style = typography.h3,
                    color = colors.textPrimary,
                )
                Text(
                    text = UiDateTimeFormatter.formatReadableDate(recap.date),
                    style = typography.caption,
                    color = colors.textSecondary,
                )
            }
            StatusBadge(
                text = "${recap.actualMinutes} min logged",
                backgroundColor = colors.elevatedSurface,
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            color = colors.primary,
            trackColor = colors.elevatedSurface,
        )
        Text(
            text = "Blocks: ${recap.completedBlockCount}/${recap.plannedBlockCount} completed · " +
                "Habits: ${recap.completedHabitCount}/${recap.activeHabitCount} · " +
                "Events: ${recap.scheduledEventCount}",
            style = typography.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun DailyRecapDialog(
    recap: DailyRecapSummary,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Recap — ${recap.date}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Planned TimeBlocks: ${recap.plannedBlockCount} " +
                        "(${recap.completedBlockCount} completed, ${recap.skippedBlockCount} skipped, " +
                        "${recap.cancelledBlockCount} cancelled, ${recap.pendingBlockCount} pending)",
                    style = PersonalOSTheme.typography.body,
                )
                Text(
                    text = "Planned vs Actual Time: ${recap.plannedMinutes} min planned · ${recap.actualMinutes} min actual",
                    style = PersonalOSTheme.typography.body,
                )
                Text(
                    text = "Actual Activities: ${recap.plannedDerivedActivityCount} from TimeBlocks · " +
                        "${recap.spontaneousActivityCount} spontaneous",
                    style = PersonalOSTheme.typography.body,
                )
                Text(
                    text = "Habits: ${recap.completedHabitCount} of ${recap.activeHabitCount} completed",
                    style = PersonalOSTheme.typography.body,
                )
                if (recap.actualActivities.isNotEmpty()) {
                    Text(
                        text = "Logged today: " + recap.actualActivities.joinToString { "${it.name} (${it.durationMinutes}m)" },
                        style = PersonalOSTheme.typography.caption,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun QuickTimeBlockDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, startHm: String, endHm: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var startHm by remember { mutableStateOf("09:00") }
    var endHm by remember { mutableStateOf("10:00") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick TimeBlock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startHm, onValueChange = { startHm = it }, label = { Text("Start") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = endHm, onValueChange = { endHm = it }, label = { Text("End") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, startHm, endHm) }, enabled = title.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun QuickActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, minutes: Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var minsText by remember { mutableStateOf("30") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Activity") }, singleLine = true)
                OutlinedTextField(value = minsText, onValueChange = { minsText = it }, label = { Text("Minutes") }, singleLine = true)
            }
        },
        confirmButton = {
            val mins = minsText.trim().toLongOrNull() ?: 0L
            TextButton(onClick = { onConfirm(name, mins) }, enabled = name.isNotBlank() && mins > 0L) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun QuickTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Task") },
        text = {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title) }, enabled = title.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
