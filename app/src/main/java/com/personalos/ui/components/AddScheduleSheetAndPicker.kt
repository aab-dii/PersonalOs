package com.personalos.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.growth.LifeDomain
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class AddScheduleMode {
    FOCUS_BLOCK,
    EVENT,
    LOG_ACTIVITY,
}

@Composable
fun AddScheduleFullScreenSheet(
    defaultDate: String,
    initialMode: AddScheduleMode = AddScheduleMode.FOCUS_BLOCK,
    initialBlock: TimeBlock? = null,
    initialTask: Task? = null,
    initialDomainId: String? = null,
    isSeriesEditMode: Boolean = false,
    availableTasks: List<Task> = emptyList(),
    availableDomains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onCreateTimeBlock: (
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
        inheritFromTaskIfUnspecified: Boolean,
    ) -> Unit,
    onSaveEdit: (
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        lifeDomainId: String?,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSaveSeriesEdit: (
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        note: String?,
        lifeDomainId: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onCreateEvent: (
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        location: String?,
        note: String?,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onRecordActivity: (
        name: String,
        durationMinutes: Long,
        category: String?,
        note: String?,
        lifeDomainId: String?,
    ) -> Unit = { _, _, _, _, _ -> },
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    val isEditMode = initialBlock != null

    val initialTimes = remember(initialBlock) {
        if (initialBlock == null) {
            (11 * 60) to (12 * 60 + 15)
        } else {
            val zone = runCatching { ZoneId.of(initialBlock.zoneId) }.getOrDefault(ZoneId.systemDefault())
            val sLocal = Instant.ofEpochMilli(initialBlock.startAt).atZone(zone).toLocalTime()
            val eLocal = Instant.ofEpochMilli(initialBlock.endAt).atZone(zone).toLocalTime()
            val sMins = (sLocal.hour * 60 + sLocal.minute).coerceIn(0, 23 * 60 + 45)
            val rawEnd = eLocal.hour * 60 + eLocal.minute
            val eMins = if (rawEnd > sMins) rawEnd.coerceAtMost(23 * 60 + 59) else (sMins + 60).coerceAtMost(23 * 60 + 59)
            sMins to eMins
        }
    }

    var mode by remember(initialMode, initialBlock) {
        mutableStateOf(if (initialBlock != null) AddScheduleMode.FOCUS_BLOCK else initialMode)
    }
    var title by remember(initialBlock, initialTask) {
        mutableStateOf(initialBlock?.title ?: initialTask?.title.orEmpty())
    }
    var extraField by remember { mutableStateOf("") }
    var note by remember(initialBlock, initialTask) {
        mutableStateOf(initialBlock?.note ?: initialTask?.description.orEmpty())
    }
    var selectedTaskId by remember(initialBlock, initialTask) {
        mutableStateOf(initialBlock?.taskId ?: initialTask?.id)
    }
    var selectedDomainId by remember(initialBlock, initialTask, initialDomainId) {
        mutableStateOf(initialBlock?.lifeDomainId ?: initialDomainId ?: initialTask?.lifeDomainId)
    }
    var hasExplicitDomainChoice by remember(initialBlock, initialDomainId) {
        mutableStateOf(initialBlock != null || initialDomainId != null)
    }
    var recurrence by remember {
        mutableStateOf(if (isSeriesEditMode) RecurrencePattern.WEEKLY else RecurrencePattern.NONE)
    }
    var selectedDate by remember(defaultDate, initialBlock) {
        mutableStateOf((initialBlock?.date ?: defaultDate).ifBlank { LocalDate.now().toString() })
    }
    var selectedRecurrenceDays by remember(selectedDate) {
        val anchorDay = runCatching { LocalDate.parse(selectedDate).dayOfWeek }.getOrNull()
        mutableStateOf(setOfNotNull(anchorDay))
    }
    var startMinutes by remember(initialTimes) { mutableIntStateOf(initialTimes.first) }
    var endMinutes by remember(initialTimes) { mutableIntStateOf(initialTimes.second) }
    var showDateTimePicker by remember { mutableStateOf(false) }
    var showTaskSelector by remember { mutableStateOf(false) }

    val durationMinutes = (endMinutes - startMinutes).coerceAtLeast(15)
    val startHm = formatMinutesAsHm(startMinutes)
    val endHm = formatMinutesAsHm(endMinutes)
    val friendlyDate = UiDateTimeFormatter.formatFriendlyDate(selectedDate)
    val durationLabel = UiDateTimeFormatter.formatMinutesAsHoursMinutes(durationMinutes.toLong())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.pageBackgroundBrush)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = spacing.pageHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SubpageTopHeader(
                title = if (isEditMode) "Edit Focus Block" else "Add to Schedule",
                onBack = onDismiss,
                applyStatusBarPadding = false,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isEditMode) {
                    Text(
                        text = "1. CHOOSE WHAT TO RECORD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryAccent,
                    )

                    ScheduleModeCard(
                        code = "FB",
                        tone = ActivityCardTone.BLUE,
                        title = "Focus Block (Planned Work)",
                        subtitle = "Reserve calendar time for a task",
                        selected = mode == AddScheduleMode.FOCUS_BLOCK,
                        onClick = { mode = AddScheduleMode.FOCUS_BLOCK },
                    )
                    ScheduleModeCard(
                        code = "EV",
                        tone = ActivityCardTone.PURPLE,
                        title = "Event (Fixed Appointment)",
                        subtitle = "Meetings, classes, or calls at a set time",
                        selected = mode == AddScheduleMode.EVENT,
                        onClick = { mode = AddScheduleMode.EVENT },
                    )
                    ScheduleModeCard(
                        code = "LG",
                        tone = ActivityCardTone.AMBER,
                        title = "Log Activity (Already Done)",
                        subtitle = "Record unplanned work or rest finished",
                        selected = mode == AddScheduleMode.LOG_ACTIVITY,
                        onClick = { mode = AddScheduleMode.LOG_ACTIVITY },
                    )

                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = if (isEditMode) "FOCUS BLOCK DETAILS" else "2. DETAILS & TASK LINK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryAccent,
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (mode == AddScheduleMode.LOG_ACTIVITY) "ACTIVITY NAME" else "TITLE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            SoftOutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = when (mode) {
                                    AddScheduleMode.FOCUS_BLOCK -> "Focus session title"
                                    AddScheduleMode.EVENT -> "Event title"
                                    AddScheduleMode.LOG_ACTIVITY -> "Completed activity name"
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PickerTriggerColumn(
                                label = "DATE & START",
                                value = "$friendlyDate · $startHm",
                                onClick = { showDateTimePicker = true },
                                modifier = Modifier.weight(1f),
                            )
                            PickerTriggerColumn(
                                label = "DURATION",
                                value = "$durationLabel (to $endHm)",
                                onClick = { showDateTimePicker = true },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        when (mode) {
                            AddScheduleMode.FOCUS_BLOCK -> {
                                val linkedTask = availableTasks.find { it.id == selectedTaskId }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "LINK TO TASK (OPTIONAL)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { showTaskSelector = !showTaskSelector },
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.elevatedSurface.copy(alpha = 0.6f),
                                        border = BorderStroke(1.dp, colors.border),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (linkedTask != null) {
                                                    "Task: ${linkedTask.title}"
                                                } else {
                                                    "No task linked (standalone block)"
                                                },
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = if (showTaskSelector) "Done" else "Change >",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryAccent,
                                            )
                                        }
                                    }
                                    if (showTaskSelector && availableTasks.isNotEmpty()) {
                                        Column(
                                            modifier = Modifier.padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            availableTasks.take(5).forEach { task ->
                                                val isLinked = task.id == selectedTaskId
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            selectedTaskId = if (isLinked) null else task.id
                                                            if (title.isBlank()) title = task.title
                                                            if (!hasExplicitDomainChoice) {
                                                                selectedDomainId = if (isLinked) null else task.lifeDomainId
                                                            }
                                                            showTaskSelector = false
                                                        },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (isLinked) colors.elevatedSurface else colors.surface,
                                                    border = BorderStroke(1.dp, if (isLinked) primaryAccent else colors.border),
                                                ) {
                                                    Text(
                                                        text = if (isLinked) "✓ ${task.title}" else task.title,
                                                        fontSize = 11.sp,
                                                        color = if (isLinked) primaryAccent else colors.textPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isEditMode || isSeriesEditMode) {
                                    RecurrenceSelectorSection(
                                        selectedPattern = recurrence,
                                        selectedDays = selectedRecurrenceDays,
                                        onSelectPattern = { nextPattern ->
                                            recurrence = nextPattern
                                            if (nextPattern == RecurrencePattern.CUSTOM_DAYS && selectedRecurrenceDays.isEmpty()) {
                                                runCatching { LocalDate.parse(selectedDate).dayOfWeek }
                                                    .getOrNull()
                                                    ?.let { selectedRecurrenceDays = setOf(it) }
                                            }
                                        },
                                        onToggleDay = { day ->
                                            selectedRecurrenceDays = if (day in selectedRecurrenceDays) {
                                                selectedRecurrenceDays - day
                                            } else {
                                                selectedRecurrenceDays + day
                                            }
                                        },
                                    )
                                }

                                MissionDomainChipSelector(
                                    domains = availableDomains,
                                    selectedDomainId = selectedDomainId,
                                    onSelect = { domainId ->
                                        hasExplicitDomainChoice = true
                                        selectedDomainId = domainId
                                    },
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "NOTE / INSTRUCTIONS (OPTIONAL)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                    )
                                    SoftOutlinedTextField(
                                        value = note,
                                        onValueChange = { note = it },
                                        label = "Steps, sets/reps, or session notes",
                                        singleLine = false,
                                        minLines = 2,
                                    )
                                }
                            }
                            AddScheduleMode.EVENT -> {
                                SoftOutlinedTextField(
                                    value = extraField,
                                    onValueChange = { extraField = it },
                                    label = "Location / Link (Optional)",
                                )
                            }
                            AddScheduleMode.LOG_ACTIVITY -> {
                                SoftOutlinedTextField(
                                    value = extraField,
                                    onValueChange = { extraField = it },
                                    label = "Category (Optional)",
                                )
                                MissionDomainChipSelector(
                                    domains = availableDomains,
                                    selectedDomainId = selectedDomainId,
                                    onSelect = { domainId ->
                                        hasExplicitDomainChoice = true
                                        selectedDomainId = domainId
                                    },
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "NOTE / INSTRUCTIONS (OPTIONAL)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                    )
                                    SoftOutlinedTextField(
                                        value = note,
                                        onValueChange = { note = it },
                                        label = "What did you complete or observe?",
                                        singleLine = false,
                                        minLines = 2,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SoftSecondaryButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                val isCustomDaysValid = (!(!isEditMode || isSeriesEditMode)) ||
                    mode != AddScheduleMode.FOCUS_BLOCK ||
                    recurrence != RecurrencePattern.CUSTOM_DAYS ||
                    selectedRecurrenceDays.isNotEmpty()
                SoftAccentButton(
                    text = when {
                        isSeriesEditMode -> "Update This & Upcoming"
                        isEditMode -> "Save Changes"
                        mode == AddScheduleMode.FOCUS_BLOCK -> "Save Focus Block"
                        mode == AddScheduleMode.EVENT -> "Save Event"
                        else -> "Save Activity"
                    },
                    enabled = title.isNotBlank() && isCustomDaysValid,
                    onClick = {
                        val normalizedNote = note.trim().ifBlank { null }
                        val formattedDays = if (recurrence == RecurrencePattern.CUSTOM_DAYS) {
                            RecurrencePattern.formatRecurrenceDays(selectedRecurrenceDays)
                        } else {
                            null
                        }
                        if (isSeriesEditMode) {
                            onSaveSeriesEdit(
                                title.trim(),
                                selectedDate,
                                startHm,
                                endHm,
                                selectedTaskId,
                                normalizedNote,
                                selectedDomainId,
                                recurrence,
                                formattedDays,
                            )
                        } else if (isEditMode) {
                            onSaveEdit(
                                title.trim(),
                                selectedDate,
                                startHm,
                                endHm,
                                selectedTaskId,
                                normalizedNote,
                                selectedDomainId,
                            )
                        } else {
                            when (mode) {
                                AddScheduleMode.FOCUS_BLOCK -> {
                                    onCreateTimeBlock(
                                        title.trim(),
                                        selectedDate,
                                        startHm,
                                        endHm,
                                        selectedTaskId,
                                        normalizedNote,
                                        recurrence,
                                        formattedDays,
                                        selectedDomainId,
                                        !hasExplicitDomainChoice,
                                    )
                                }
                                AddScheduleMode.EVENT -> {
                                    onCreateEvent(
                                        title.trim(),
                                        selectedDate,
                                        startHm,
                                        endHm,
                                        extraField.trim().ifBlank { null },
                                        null,
                                    )
                                }
                                AddScheduleMode.LOG_ACTIVITY -> {
                                    onRecordActivity(
                                        title.trim(),
                                        durationMinutes.toLong(),
                                        extraField.trim().ifBlank { null },
                                        normalizedNote,
                                        selectedDomainId,
                                    )
                                }
                            }
                        }
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showDateTimePicker) {
        DateTimePickerModalSheet(
            initialDate = selectedDate,
            initialStartMinutes = startMinutes,
            initialEndMinutes = endMinutes,
            onDismiss = { showDateTimePicker = false },
            onApply = { pickedDate, pickedStart, pickedEnd ->
                selectedDate = pickedDate
                startMinutes = pickedStart
                endMinutes = pickedEnd
                showDateTimePicker = false
            },
        )
    }
}

@Composable
private fun ScheduleModeCard(
    code: String,
    tone: ActivityCardTone,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val toneColors = activityToneColorsFor(tone)
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = if (selected && !colors.isNight) Color(0xFFF0F7FC) else colors.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) primaryAccent else colors.border,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) primaryAccent else toneColors.tileBackground),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = code,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) onPrimaryAccent else toneColors.primaryText,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = colors.textSecondary,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(primaryAccent)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Active",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = onPrimaryAccent,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(1.5.dp, colors.border, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun PickerTriggerColumn(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    Column(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textSecondary,
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            color = colors.background,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "⌄",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
fun DateTimePickerModalSheet(
    initialDate: String,
    initialStartMinutes: Int,
    initialEndMinutes: Int,
    onDismiss: () -> Unit,
    onApply: (pickedDate: String, startMinutes: Int, endMinutes: Int) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    val today = remember { LocalDate.now() }
    val tomorrow = remember { today.plusDays(1) }
    val nextMonday = remember { today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)) }

    var pickedDate by remember(initialDate) {
        mutableStateOf(runCatching { LocalDate.parse(initialDate) }.getOrDefault(today))
    }
    var visibleMonth by remember(pickedDate) { mutableStateOf(YearMonth.from(pickedDate)) }
    var startMins by remember(initialStartMinutes) { mutableIntStateOf(initialStartMinutes.coerceIn(0, 23 * 60 + 30)) }
    var endMins by remember(initialEndMinutes) {
        mutableIntStateOf(initialEndMinutes.coerceAtLeast(initialStartMinutes + 15).coerceAtMost(23 * 60 + 45))
    }

    val weekDays = remember(pickedDate) {
        val monday = pickedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        (0L..6L).map { monday.plusDays(it) }
    }
    val durationMins = (endMins - startMins).coerceAtLeast(15)
    val durationLabel = UiDateTimeFormatter.formatMinutesAsHoursMinutes(durationMins.toLong())
    val summaryText = "${UiDateTimeFormatter.formatFriendlyDate(DateTimeUtils.toIsoDate(pickedDate))} · " +
        "${formatMinutesAsHm(startMins)} - ${formatMinutesAsHm(endMins)} ($durationMins min)"

    val sheetBg = if (colors.isNight) Color(0xFF1B2A38) else Color.White
    val scrimColor = if (colors.isNight) Color(0xFF050A0F).copy(alpha = 0.64f) else Color(0xFF0F172A).copy(alpha = 0.44f)
    val softTileBg = if (colors.isNight) Color(0xFF213242) else Color(0xFFF6F9FC)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = sheetBg,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (colors.isNight) Color(0xFF3E556B) else Color(0xFFCBD5E1)),
                        )
                    }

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
                                text = "Pick Date & Time",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = summaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryAccent,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (colors.isNight) Color(0xFF243647) else Color(0xFFF1F5F9))
                                .clickable(role = Role.Button, onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "×",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "SELECT DATE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (colors.isNight) Color(0xFF213242) else Color(0xFFF1F6FA),
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "<",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                        modifier = Modifier.clickable {
                                            val prev = visibleMonth.minusMonths(1)
                                            visibleMonth = prev
                                            pickedDate = prev.atDay(1)
                                        },
                                    )
                                    Text(
                                        text = visibleMonth.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = ">",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                        modifier = Modifier.clickable {
                                            val next = visibleMonth.plusMonths(1)
                                            visibleMonth = next
                                            pickedDate = next.atDay(1)
                                        },
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuickDateChip("Today", pickedDate == today) {
                                pickedDate = today
                                visibleMonth = YearMonth.from(today)
                            }
                            QuickDateChip("Tomorrow", pickedDate == tomorrow) {
                                pickedDate = tomorrow
                                visibleMonth = YearMonth.from(tomorrow)
                            }
                            QuickDateChip("Next Mon", pickedDate == nextMonday) {
                                pickedDate = nextMonday
                                visibleMonth = YearMonth.from(nextMonday)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            weekDays.forEach { day ->
                                val isActive = day == pickedDate
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { pickedDate = day },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isActive) colors.surface else softTileBg,
                                    border = BorderStroke(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) primaryAccent else colors.border,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                    ) {
                                        Text(
                                            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActive) colors.textPrimary else colors.textSecondary,
                                        )
                                        if (isActive) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(primaryAccent),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = day.dayOfMonth.toString(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = onPrimaryAccent,
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = day.dayOfMonth.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val mintColors = activityToneColorsFor(ActivityCardTone.MINT)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "START & END TIME",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(mintColors.tileBackground)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "$durationMins min · $durationLabel",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mintColors.primaryText,
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (colors.isNight) Color(0xFF15202B) else Color(0xFFF6F9FC),
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TimeWheelColumn(
                                    label = "START",
                                    currentMinutes = startMins,
                                    onStep = { delta ->
                                        val nextStart = (startMins + delta).coerceIn(0, 23 * 60 + 30)
                                        val currentDur = (endMins - startMins).coerceAtLeast(15)
                                        startMins = nextStart
                                        endMins = (nextStart + currentDur).coerceAtMost(23 * 60 + 45)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "→",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textSecondary,
                                )
                                TimeWheelColumn(
                                    label = "END",
                                    currentMinutes = endMins,
                                    onStep = { delta ->
                                        endMins = (endMins + delta).coerceIn(startMins + 15, 23 * 60 + 45)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "QUICK DURATION",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                        )
                        val presets = listOf(
                            30 to "30m",
                            45 to "45m",
                            60 to "1h",
                            75 to "1h 15m",
                            120 to "2h",
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            presets.forEach { (mins, label) ->
                                val active = durationMins == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            endMins = (startMins + mins).coerceAtMost(23 * 60 + 45)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) primaryAccent else softTileBg,
                                    border = if (active) null else BorderStroke(1.dp, colors.border),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (active) onPrimaryAccent else colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SoftSecondaryButton(
                            text = "Cancel",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        SoftAccentButton(
                            text = "Apply Schedule",
                            onClick = {
                                onApply(DateTimeUtils.toIsoDate(pickedDate), startMins, endMins)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val onPrimaryAccent = v2OnPrimaryAccentColor()
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) primaryAccent else if (colors.isNight) Color(0xFF213242) else Color(0xFFF6F9FC),
        border = if (active) null else BorderStroke(1.dp, colors.border),
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
            color = if (active) onPrimaryAccent else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun TimeWheelColumn(
    label: String,
    currentMinutes: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val primaryAccent = v2PrimaryAccentColor()
    val prevMins = (currentMinutes - 15).coerceAtLeast(0)
    val nextMins = (currentMinutes + 15).coerceAtMost(23 * 60 + 45)
    val activeFill = if (colors.isNight) Color(0xFF1C344A) else Color(0xFFE6F2FA)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = primaryAccent,
        )
        Text(
            text = formatSpacedHm(prevMins),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            modifier = Modifier
                .alpha(0.45f)
                .clickable { onStep(-15) }
                .padding(vertical = 2.dp, horizontal = 8.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = activeFill,
            border = BorderStroke(1.5.dp, primaryAccent),
        ) {
            Box(
                modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatSpacedHm(currentMinutes),
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
            }
        }
        Text(
            text = formatSpacedHm(nextMins),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textSecondary,
            modifier = Modifier
                .alpha(0.45f)
                .clickable { onStep(15) }
                .padding(vertical = 2.dp, horizontal = 8.dp),
        )
    }
}

private fun formatMinutesAsHm(totalMinutes: Int): String {
    val h = (totalMinutes / 60).coerceIn(0, 23)
    val m = (totalMinutes % 60).coerceIn(0, 59)
    return "%02d:%02d".format(Locale.ENGLISH, h, m)
}

private fun formatSpacedHm(totalMinutes: Int): String {
    val h = (totalMinutes / 60).coerceIn(0, 23)
    val m = (totalMinutes % 60).coerceIn(0, 59)
    return "%02d : %02d".format(Locale.ENGLISH, h, m)
}
