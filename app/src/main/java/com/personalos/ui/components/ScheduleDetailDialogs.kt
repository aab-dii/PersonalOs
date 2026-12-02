package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.LifeDomain
import java.time.ZoneId

@Composable
fun TimeBlockDetailDialog(
    block: TimeBlock,
    linkedTaskTitle: String? = null,
    availableTasks: List<Task> = emptyList(),
    availableDomains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    onCancel: () -> Unit,
    onReschedule: (newDate: String, startHm: String, endHm: String) -> Unit,
    onSaveEdit: (TimeBlock) -> Unit,
    onDelete: () -> Unit,
    onSaveSeriesEdit: (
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
    onDeleteUpcomingInSeries: () -> Unit = {},
    onDeleteAllInSeries: () -> Unit = {},
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var showEditForm by remember { mutableStateOf(false) }
    var showSeriesEditScopeDialog by remember { mutableStateOf(false) }
    var isSeriesEditMode by remember { mutableStateOf(false) }
    var showReschedule by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                    Text(
                        text = "TimeBlock Detail",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    SoftSecondaryButton(
                        text = "Edit",
                        onClick = {
                            if (block.seriesId != null && block.status == TimeBlockStatus.PLANNED) {
                                showSeriesEditScopeDialog = true
                            } else {
                                isSeriesEditMode = false
                                showEditForm = true
                            }
                        },
                        size = SoftButtonSize.COMPACT,
                    )
                }

                if (block.status == TimeBlockStatus.COMPLETED) {
                    FeedbackBanner(
                        message = "Completed & ActualActivity Created (${block.durationMinutes}m logged)",
                        tone = FeedbackTone.SUCCESS,
                        onDismiss = {},
                    )
                }

                SoftMinimalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(
                            text = "TimeBlock",
                            backgroundColor = colors.elevatedSurface,
                            contentColor = colors.primary,
                        )
                        StatusBadge(
                            text = block.status.name.lowercase().replaceFirstChar { it.uppercase() },
                            backgroundColor = when (block.status) {
                                TimeBlockStatus.COMPLETED -> colors.categoryWellbeing
                                TimeBlockStatus.SKIPPED -> colors.categoryPersonal
                                TimeBlockStatus.CANCELLED -> colors.categoryNotes
                                TimeBlockStatus.PLANNED -> colors.elevatedSurface
                            },
                        )
                    }
                    Text(
                        text = block.title,
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${UiDateTimeFormatter.formatReadableDate(block.date)} · ${
                            UiDateTimeFormatter.formatTimeRange(block.startAt, block.endAt, block.zoneId)
                        } (${block.zoneId})",
                        style = typography.body,
                        color = colors.textSecondary,
                    )
                    linkedTaskTitle?.let { taskTitle ->
                        Text(
                            text = "Linked Task: $taskTitle",
                            style = typography.label,
                            color = colors.primary,
                        )
                    }
                    if (block.seriesId != null) {
                        StatusBadge(
                            text = "↻ Recurring Series",
                            backgroundColor = colors.elevatedSurface,
                            contentColor = colors.primary,
                        )
                    }
                    block.lifeDomainId?.let { dId ->
                        availableDomains.find { it.id == dId }?.let { domain ->
                            StatusBadge(
                                text = "Mission: ${domain.name}",
                                backgroundColor = colors.elevatedSurface,
                                contentColor = colors.primary,
                            )
                        }
                    }
                    block.note?.let { n ->
                        Text(
                            text = n,
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                    }
                    Text(
                        text = "ActualActivity survives even if this block is deleted.",
                        style = typography.caption,
                        color = colors.textSecondary,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Text(
                        text = "Schedule Actions",
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    if (block.status != TimeBlockStatus.COMPLETED && block.status != TimeBlockStatus.CANCELLED) {
                        SoftAccentButton(
                            text = "Complete & Log ActualActivity",
                            onClick = onComplete,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        if (block.status != TimeBlockStatus.COMPLETED) {
                            SoftSecondaryButton(
                                text = "Reschedule",
                                onClick = { showReschedule = true },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (block.status == TimeBlockStatus.PLANNED) {
                            SoftToneButton(
                                text = "Skip Block",
                                containerColor = colors.categoryPersonal,
                                onClick = onSkip,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (block.status == TimeBlockStatus.PLANNED) {
                        SoftToneButton(
                            text = "Cancel TimeBlock",
                            containerColor = colors.categoryNotes,
                            onClick = onCancel,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SoftSecondaryButton(
                        text = "Delete TimeBlock",
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showSeriesEditScopeDialog) {
        Dialog(
            onDismissRequest = { showSeriesEditScopeDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GradientModalSurface(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
            ) {
                Column(
                    modifier = Modifier.padding(spacing.space24),
                    verticalArrangement = Arrangement.spacedBy(spacing.space12),
                ) {
                    Text(
                        text = "Edit Recurring Schedule",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Choose whether to update only this occurrence or rebuild this & upcoming planned occurrences from ${UiDateTimeFormatter.formatFriendlyDate(block.date)}. Completed and historical records stay untouched.",
                        style = typography.body,
                        color = colors.textSecondary,
                    )
                    SoftSecondaryButton(
                        text = "This occurrence only",
                        onClick = {
                            showSeriesEditScopeDialog = false
                            isSeriesEditMode = false
                            showEditForm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SoftPrimaryButton(
                        text = "This & upcoming planned",
                        onClick = {
                            showSeriesEditScopeDialog = false
                            isSeriesEditMode = true
                            showEditForm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SoftSecondaryButton(
                        text = "Cancel",
                        onClick = { showSeriesEditScopeDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showEditForm) {
        AddScheduleFullScreenSheet(
            defaultDate = block.date,
            initialBlock = block,
            isSeriesEditMode = isSeriesEditMode,
            availableTasks = availableTasks,
            availableDomains = availableDomains,
            onDismiss = {
                showEditForm = false
                isSeriesEditMode = false
            },
            onCreateTimeBlock = { _, _, _, _, _, _, _, _, _, _ -> },
            onSaveEdit = { newTitle, newDate, startHm, endHm, taskId, newNote, newDomainId ->
                val start = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, startHm, block.zoneId)
                val end = UiDateTimeFormatter.parseHourMinuteToEpoch(newDate, endHm, block.zoneId)
                if (start != null && end != null && end > start) {
                    onSaveEdit(
                        block.copy(
                            title = newTitle,
                            date = newDate,
                            startAt = start,
                            endAt = end,
                            taskId = taskId,
                            lifeDomainId = newDomainId,
                            note = newNote,
                        ),
                    )
                }
                showEditForm = false
                isSeriesEditMode = false
            },
            onSaveSeriesEdit = { newTitle, newPivotDate, startHm, endHm, taskId, newNote, newDomainId, newRecurrence, newRecurrenceDays ->
                onSaveSeriesEdit(
                    block,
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
                showEditForm = false
                isSeriesEditMode = false
            },
        )
    }

    if (showReschedule) {
        RescheduleDialog(
            block = block,
            onDismiss = { showReschedule = false },
            onConfirm = { newDate, startHm, endHm ->
                onReschedule(newDate, startHm, endHm)
                showReschedule = false
            },
        )
    }

    if (showDeleteConfirm) {
        if (block.seriesId != null) {
            Dialog(
                onDismissRequest = { showDeleteConfirm = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                GradientModalSurface(
                    modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.space24),
                        verticalArrangement = Arrangement.spacedBy(spacing.space12),
                    ) {
                        Text(
                            text = "Delete Recurring Schedule",
                            style = typography.h3,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Completed, skipped, cancelled, and historical occurrences remain untouched, and logged ActualActivities are preserved.",
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                        SoftSecondaryButton(
                            text = "Delete this occurrence only",
                            onClick = {
                                showDeleteConfirm = false
                                onDelete()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SoftToneButton(
                            text = "Delete this & upcoming planned",
                            containerColor = colors.categoryPersonal,
                            onClick = {
                                showDeleteConfirm = false
                                onDeleteUpcomingInSeries()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SoftToneButton(
                            text = "Delete all planned in series",
                            containerColor = colors.categoryNotes,
                            onClick = {
                                showDeleteConfirm = false
                                onDeleteAllInSeries()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SoftSecondaryButton(
                            text = "Cancel",
                            onClick = { showDeleteConfirm = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            SoftConfirmationDialog(
                title = "Delete TimeBlock?",
                message = "Removes this planned block. Any logged ActualActivity stays intact.",
                confirmLabel = "Delete Block",
                confirmContainerColor = colors.categoryNotes,
                onConfirm = {
                    showDeleteConfirm = false
                    onDelete()
                },
                onDismiss = { showDeleteConfirm = false },
            )
        }
    }
}

@Composable
fun RescheduleDialog(
    block: TimeBlock,
    onDismiss: () -> Unit,
    onConfirm: (newDate: String, startHm: String, endHm: String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var date by remember(block) { mutableStateOf(block.date) }
    var startHm by remember(block) {
        mutableStateOf(UiDateTimeFormatter.formatEpochToHourMinute(block.startAt, block.zoneId))
    }
    var endHm by remember(block) {
        mutableStateOf(UiDateTimeFormatter.formatEpochToHourMinute(block.endAt, block.zoneId))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                Text("Reschedule TimeBlock", style = typography.h4, color = colors.textPrimary)
                SoftOutlinedTextField(
                    value = date,
                    onValueChange = {
                        date = it
                        validationError = null
                    },
                    label = "Date (YYYY-MM-DD)",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    SoftOutlinedTextField(
                        value = startHm,
                        onValueChange = {
                            startHm = it
                            validationError = null
                        },
                        label = "Start (HH:mm)",
                        modifier = Modifier.weight(1f),
                    )
                    SoftOutlinedTextField(
                        value = endHm,
                        onValueChange = {
                            endHm = it
                            validationError = null
                        },
                        label = "End (HH:mm)",
                        modifier = Modifier.weight(1f),
                    )
                }
                validationError?.let { Text(it, style = typography.caption, color = colors.error) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Reschedule",
                        onClick = {
                            val s = UiDateTimeFormatter.parseHourMinuteToEpoch(date.trim(), startHm, block.zoneId)
                            val e = UiDateTimeFormatter.parseHourMinuteToEpoch(date.trim(), endHm, block.zoneId)
                            if (s == null || e == null || e <= s) {
                                validationError = "Provide a valid YYYY-MM-DD date and end time after start time."
                            } else {
                                onConfirm(date.trim(), startHm, endHm)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun EventDetailAndFormDialog(
    event: Event? = null,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (title: String, date: String, startHm: String, endHm: String, location: String?, note: String?) -> Unit,
    onCancelEvent: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var title by remember(event) { mutableStateOf(event?.title.orEmpty()) }
    var date by remember(event, defaultDate) { mutableStateOf(event?.date ?: defaultDate) }
    var startHm by remember(event) {
        mutableStateOf(event?.let { UiDateTimeFormatter.formatEpochToHourMinute(it.startAt, it.zoneId) } ?: "11:00")
    }
    var endHm by remember(event) {
        mutableStateOf(event?.let { UiDateTimeFormatter.formatEpochToHourMinute(it.endAt, it.zoneId) } ?: "12:00")
    }
    var location by remember(event) { mutableStateOf(event?.location.orEmpty()) }
    var note by remember(event) { mutableStateOf(event?.note.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                    Text(
                        text = if (event == null) "New Event" else "Event Detail & Form",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Box(modifier = Modifier.size(40.dp))
                }

                if (event != null) {
                    SoftMinimalCard {
                        StatusBadge(
                            text = if (event.status == EventStatus.SCHEDULED) "Scheduled Event" else "Cancelled Event",
                            backgroundColor = if (event.status == EventStatus.SCHEDULED) {
                                colors.categoryLearning
                            } else {
                                colors.categoryNotes
                            },
                        )
                        Text(event.title, style = typography.h3, color = colors.textPrimary)
                        Text(
                            text = "${UiDateTimeFormatter.formatReadableDate(event.date)} · ${
                                UiDateTimeFormatter.formatTimeRange(event.startAt, event.endAt, event.zoneId)
                            }",
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                        event.location?.let { loc ->
                            Text("Location: $loc", style = typography.caption, color = colors.textSecondary)
                        }
                    }
                }

                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                )
                SoftOutlinedTextField(
                    value = date,
                    onValueChange = {
                        date = it
                        validationError = null
                    },
                    label = "Date (YYYY-MM-DD)",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    SoftOutlinedTextField(
                        value = startHm,
                        onValueChange = {
                            startHm = it
                            validationError = null
                        },
                        label = "Start (HH:mm)",
                        modifier = Modifier.weight(1f),
                    )
                    SoftOutlinedTextField(
                        value = endHm,
                        onValueChange = {
                            endHm = it
                            validationError = null
                        },
                        label = "End (HH:mm)",
                        modifier = Modifier.weight(1f),
                    )
                }
                SoftOutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = "Location (Optional)",
                )
                SoftOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (Optional)",
                    singleLine = false,
                    minLines = 2,
                )
                validationError?.let { Text(it, style = typography.caption, color = colors.error) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftPrimaryButton(
                        text = "Save Event",
                        enabled = title.isNotBlank(),
                        onClick = {
                            val zoneId = event?.zoneId ?: ZoneId.systemDefault().id
                            val s = UiDateTimeFormatter.parseHourMinuteToEpoch(date.trim(), startHm, zoneId)
                            val e = UiDateTimeFormatter.parseHourMinuteToEpoch(date.trim(), endHm, zoneId)
                            if (s == null || e == null || e <= s) {
                                validationError = "End time must be after start time."
                            } else {
                                onSave(
                                    title.trim(),
                                    date.trim(),
                                    startHm,
                                    endHm,
                                    location.trim().ifBlank { null },
                                    note.trim().ifBlank { null },
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    if (event != null && event.status == EventStatus.SCHEDULED && onCancelEvent != null) {
                        SoftToneButton(
                            text = "Cancel Event",
                            containerColor = colors.categoryNotes,
                            onClick = onCancelEvent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActualActivityDetailAndFormDialog(
    activity: ActualActivity? = null,
    availableDomains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (name: String, durationMinutes: Long, category: String?, note: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var name by remember(activity) { mutableStateOf(activity?.name.orEmpty()) }
    var minutesText by remember(activity) { mutableStateOf((activity?.durationMinutes ?: 30L).toString()) }
    var category by remember(activity) { mutableStateOf(activity?.category.orEmpty()) }
    var note by remember(activity) { mutableStateOf(activity?.note.orEmpty()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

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
                    Text(
                        text = "Actual Activity",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    if (activity != null && onDelete != null) {
                        SoftToneButton(
                            text = "Delete",
                            containerColor = colors.categoryNotes,
                            onClick = { showDeleteConfirm = true },
                            size = SoftButtonSize.COMPACT,
                        )
                    } else {
                        Box(modifier = Modifier.size(40.dp))
                    }
                }

                if (activity != null) {
                    SoftMinimalCard {
                        StatusBadge(
                            text = "Logged Activity",
                            backgroundColor = colors.categoryWellbeing,
                        )
                        Text(activity.name, style = typography.h3, color = colors.textPrimary)
                        val sourceLabel = if (activity.timeBlockId != null) "From TimeBlock" else "Spontaneous"
                        Text(
                            text = "${UiDateTimeFormatter.formatFriendlyDate(activity.date)} · Duration: ${activity.durationMinutes} min · $sourceLabel",
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                        activity.lifeDomainId?.let { dId ->
                            availableDomains.find { it.id == dId }?.let { domain ->
                                StatusBadge(
                                    text = "Mission: ${domain.name}",
                                    backgroundColor = colors.elevatedSurface,
                                    contentColor = colors.primary,
                                )
                            }
                        }
                        Text(
                            text = "Independent record (survives TimeBlock delete)",
                            style = typography.caption,
                            color = colors.primary,
                        )
                    }
                }

                SoftOutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Activity Name",
                )
                val mins = minutesText.trim().toLongOrNull() ?: 0L
                SoftOutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    label = "Duration (minutes)",
                    errorText = if (minutesText.isNotBlank() && mins <= 0L) "Duration must be positive" else null,
                )
                SoftOutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Category (Optional)",
                )
                SoftOutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Notes (Optional)",
                    singleLine = false,
                    minLines = 2,
                )

                SoftPrimaryButton(
                    text = "Save",
                    enabled = name.isNotBlank() && mins > 0L,
                    onClick = {
                        onSave(
                            name.trim(),
                            mins,
                            category.trim().ifBlank { null },
                            note.trim().ifBlank { null },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showDeleteConfirm && onDelete != null) {
        SoftConfirmationDialog(
            title = "Delete ActualActivity?",
            message = "Removes this logged activity record.",
            confirmLabel = "Delete Activity",
            confirmContainerColor = colors.categoryNotes,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}
