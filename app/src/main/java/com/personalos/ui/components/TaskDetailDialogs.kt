package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.LifeDomain

@Composable
fun TaskFormDialog(
    initialTask: Task? = null,
    domains: List<LifeDomain> = emptyList(),
    initialDomainId: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        priority: TaskPriority,
        deadlineDate: String?,
        description: String?,
        recurrencePattern: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
    ) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var title by remember(initialTask) { mutableStateOf(initialTask?.title.orEmpty()) }
    var description by remember(initialTask) { mutableStateOf(initialTask?.description.orEmpty()) }
    var deadline by remember(initialTask) { mutableStateOf(initialTask?.deadlineDate.orEmpty()) }
    var priority by remember(initialTask) { mutableStateOf(initialTask?.priority ?: TaskPriority.MEDIUM) }
    var recurrencePattern by remember(initialTask) {
        mutableStateOf(initialTask?.recurrencePattern ?: RecurrencePattern.NONE)
    }
    var selectedRecurrenceDays by remember(initialTask) {
        mutableStateOf(RecurrencePattern.parseRecurrenceDays(initialTask?.recurrenceDays))
    }
    var selectedDomainId by remember(initialTask, initialDomainId) {
        mutableStateOf(initialTask?.lifeDomainId ?: initialDomainId)
    }
    var deadlineError by remember { mutableStateOf<String?>(null) }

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
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text(
                        text = if (initialTask == null) "Add New Task" else "Edit Task",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    SoftIconButton(
                        symbol = "✓",
                        enabled = title.isNotBlank(),
                        isAccent = true,
                        onClick = {
                            val normalizedDeadline = deadline.trim().ifBlank { null }
                            val isValidDeadline = normalizedDeadline == null ||
                                runCatching { DateTimeUtils.parseIsoDate(normalizedDeadline) }.isSuccess
                            if (!isValidDeadline) {
                                deadlineError = "Use ISO format YYYY-MM-DD (e.g. 2026-11-20)"
                            } else {
                                val normalizedDays = if (recurrencePattern == RecurrencePattern.CUSTOM_DAYS) {
                                    RecurrencePattern.formatRecurrenceDays(selectedRecurrenceDays)
                                } else {
                                    null
                                }
                                onConfirm(
                                    title.trim(),
                                    priority,
                                    normalizedDeadline,
                                    description.trim().ifBlank { null },
                                    recurrencePattern,
                                    normalizedDays,
                                    selectedDomainId,
                                )
                            }
                        },
                    )
                }

                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    errorText = if (title.isBlank()) null else null,
                )

                SoftOutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (Optional)",
                    singleLine = false,
                    minLines = 2,
                )

                SoftOutlinedTextField(
                    value = deadline,
                    onValueChange = {
                        deadline = it
                        deadlineError = null
                    },
                    label = "Target Date YYYY-MM-DD (Optional)",
                    errorText = deadlineError,
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Text(
                        text = "Priority",
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        val options = listOf(
                            Triple(TaskPriority.LOW, "Low", colors.categoryWellbeing),
                            Triple(TaskPriority.MEDIUM, "Medium", colors.categoryPersonal),
                            Triple(TaskPriority.HIGH, "High", colors.categoryNotes),
                        )
                        options.forEach { (itemPriority, label, chipBg) ->
                            val selected = priority == itemPriority
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { priority = itemPriority },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) chipBg else colors.surface,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.border,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = spacing.space8),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.onCategoryChip else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    RecurrenceSelectorSection(
                        selectedPattern = recurrencePattern,
                        selectedDays = selectedRecurrenceDays,
                        onSelectPattern = { recurrencePattern = it },
                        onToggleDay = { day ->
                            selectedRecurrenceDays = if (day in selectedRecurrenceDays) {
                                selectedRecurrenceDays - day
                            } else {
                                selectedRecurrenceDays + day
                            }
                        },
                        title = "Repeat",
                    )
                    if (recurrencePattern != RecurrencePattern.NONE) {
                        Text(
                            text = "Completing this task automatically creates the next ${recurrencePattern.displayLabel.lowercase()} occurrence.",
                            style = typography.caption,
                            color = colors.primary,
                        )
                    }
                }

                MissionDomainChipSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )

                val isCustomDaysValid = recurrencePattern != RecurrencePattern.CUSTOM_DAYS ||
                    selectedRecurrenceDays.isNotEmpty()
                SoftPrimaryButton(
                    text = "Save",
                    enabled = title.isNotBlank() && isCustomDaysValid,
                    onClick = {
                        val normalizedDeadline = deadline.trim().ifBlank { null }
                        val isValidDeadline = normalizedDeadline == null ||
                            runCatching { DateTimeUtils.parseIsoDate(normalizedDeadline) }.isSuccess
                        if (!isValidDeadline) {
                            deadlineError = "Use ISO format YYYY-MM-DD (e.g. 2026-11-20)"
                        } else {
                            val normalizedDays = if (recurrencePattern == RecurrencePattern.CUSTOM_DAYS) {
                                RecurrencePattern.formatRecurrenceDays(selectedRecurrenceDays)
                            } else {
                                null
                            }
                            onConfirm(
                                title.trim(),
                                priority,
                                normalizedDeadline,
                                description.trim().ifBlank { null },
                                recurrencePattern,
                                normalizedDays,
                                selectedDomainId,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun TaskDetailAndEditDialog(
    item: TaskWithTimeBlocks,
    domains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onUpdateStatus: (TaskStatus) -> Unit,
    onSaveEdit: (Task) -> Unit,
    onScheduleBlock: () -> Unit,
    onArchive: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    val task = item.task

    var showEditForm by remember { mutableStateOf(false) }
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
                    Text(
                        text = "Task Detail",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                        SoftSecondaryButton(
                            text = "Edit",
                            onClick = { showEditForm = true },
                            size = SoftButtonSize.COMPACT,
                        )
                        SoftToneButton(
                            text = "Archive",
                            containerColor = colors.categoryNotes,
                            onClick = { showArchiveConfirm = true },
                            size = SoftButtonSize.COMPACT,
                        )
                    }
                }

                SoftMinimalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val priorityBg = when (task.priority) {
                            TaskPriority.HIGH -> colors.categoryNotes
                            TaskPriority.MEDIUM -> colors.categoryPersonal
                            TaskPriority.LOW -> colors.categoryWellbeing
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusBadge(
                                text = "${task.priority.name.lowercase().replaceFirstChar { it.uppercase() }} Priority",
                                backgroundColor = priorityBg,
                            )
                            if (task.recurrencePattern != RecurrencePattern.NONE) {
                                val recurrenceLabel = if (task.recurrencePattern == RecurrencePattern.CUSTOM_DAYS && !task.recurrenceDays.isNullOrBlank()) {
                                    "↻ ${task.recurrenceDays}"
                                } else {
                                    "↻ ${task.recurrencePattern.displayLabel}"
                                }
                                StatusBadge(
                                    text = recurrenceLabel,
                                    backgroundColor = colors.elevatedSurface,
                                    contentColor = colors.primary,
                                )
                            }
                        }
                        task.deadlineDate?.let { due ->
                            Text(
                                text = "Due ${UiDateTimeFormatter.formatFriendlyDate(due)}",
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Text(
                        text = task.title,
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    task.lifeDomainId?.let { dId ->
                        domains.find { it.id == dId }?.let { domain ->
                            StatusBadge(
                                text = "Mission: ${domain.name}",
                                backgroundColor = colors.elevatedSurface,
                                contentColor = colors.primary,
                            )
                        }
                    }
                    task.description?.let { desc ->
                        Text(
                            text = desc,
                            style = typography.body,
                            color = colors.textSecondary,
                        )
                    }

                    Text(
                        text = "STATUS (TAP TO UPDATE)",
                        style = typography.overline,
                        color = colors.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        val statusOptions = listOf(
                            TaskStatus.NOT_STARTED to "Not Started",
                            TaskStatus.IN_PROGRESS to "In Progress",
                            TaskStatus.COMPLETED to "Completed",
                        )
                        statusOptions.forEach { (statusOption, label) ->
                            val isSelected = task.status == statusOption
                            val bg = when {
                                !isSelected -> colors.elevatedSurface
                                statusOption == TaskStatus.COMPLETED -> colors.categoryWellbeing
                                statusOption == TaskStatus.IN_PROGRESS -> colors.primary
                                else -> colors.primaryButtonContainer
                            }
                            val fg = when {
                                !isSelected -> colors.textSecondary
                                statusOption == TaskStatus.COMPLETED -> colors.onCategoryChip
                                statusOption == TaskStatus.IN_PROGRESS -> colors.onPrimary
                                else -> colors.primaryButtonContent
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(PersonalOSTheme.shapes.pill)
                                    .background(bg)
                                    .clickable { onUpdateStatus(statusOption) }
                                    .padding(vertical = spacing.space8, horizontal = spacing.space4),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    Text(
                        text = "Linked TimeBlocks (${item.timeBlocks.size})",
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    if (item.timeBlocks.isEmpty()) {
                        SoftMinimalCard(containerColor = colors.elevatedSurface) {
                            Text(
                                text = "No TimeBlocks linked yet. Schedule focused blocks when ready without locking yourself in.",
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    } else {
                        item.timeBlocks.forEach { block ->
                            SoftMinimalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = block.title,
                                            style = typography.label,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "${UiDateTimeFormatter.formatFriendlyDate(block.date)} · ${UiDateTimeFormatter.formatTimeRange(block.startAt, block.endAt, block.zoneId)}",
                                            style = typography.caption,
                                            color = colors.textSecondary,
                                        )
                                    }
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
                            }
                        }
                    }
                }

                SoftPrimaryButton(
                    text = "+ Schedule TimeBlock for Task",
                    onClick = onScheduleBlock,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditForm) {
        TaskFormDialog(
            initialTask = task,
            domains = domains,
            onDismiss = { showEditForm = false },
            onConfirm = { newTitle, newPriority, newDeadline, newDescription, newRecurrence, newRecurrenceDays, newDomainId ->
                onSaveEdit(
                    task.copy(
                        title = newTitle,
                        priority = newPriority,
                        deadlineDate = newDeadline,
                        description = newDescription,
                        recurrencePattern = newRecurrence,
                        recurrenceDays = newRecurrenceDays,
                        lifeDomainId = newDomainId,
                    ),
                )
                showEditForm = false
            },
        )
    }

    if (showArchiveConfirm) {
        SoftConfirmationDialog(
            title = "Archive Task?",
            message = "Hidden from active lists. Any linked TimeBlocks and logged ActualActivities stay intact.",
            confirmLabel = "Archive Task",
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
private fun SpacerPlaceholder() {
    Box(modifier = Modifier.size(40.dp))
}
