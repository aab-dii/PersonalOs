package com.personalos.ui.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.R
import com.personalos.core.design.theme.DeepNavyBackgroundNight
import com.personalos.core.design.theme.DeepNavyText
import com.personalos.core.design.theme.OceanBlueDeepLight
import com.personalos.core.design.theme.OceanBlueGradientEndLight
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ProfileAboutChipLight
import com.personalos.core.design.theme.ProfileHeroPillLight
import com.personalos.core.design.theme.SignOutBorderLight
import com.personalos.core.design.theme.SignOutBorderNight
import com.personalos.core.design.theme.SkyBluePrimaryNight
import com.personalos.core.design.theme.SurfaceWhite
import com.personalos.core.design.theme.ThemeMode
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.ui.components.AddScheduleFullScreenSheet
import com.personalos.ui.components.AddScheduleMode
import com.personalos.ui.components.GradientModalSurface
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftAccentButton
import com.personalos.ui.components.SoftConfirmationDialog
import com.personalos.ui.components.SoftOutlinedTextField
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.SoftToneButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.TaskFormDialog
import com.personalos.ui.components.UiDateTimeFormatter
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun ProfileRoute(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onShowBottomBar: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val createBackupDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val json = pendingExportJson
        if (uri != null && json != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
        pendingExportJson = null
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { raw ->
                viewModel.validateBackupForRestore(raw)
            }
        }
    }

    val openTemplateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { raw ->
                viewModel.previewTemplateImport(raw)
            }
        }
    }

    ProfileScreen(
        themeMode = themeMode,
        state = state,
        onSelectThemeMode = onSelectThemeMode,
        onShowBottomBar = onShowBottomBar,
        onSaveLocalProfile = viewModel::saveLocalProfile,
        onSaveAvatarInitial = viewModel::saveAvatarInitial,
        onSignOutLocalSession = viewModel::signOutLocalSession,
        onCloudSyncInfo = viewModel::showCloudSyncInfo,
        onExportBackupToJson = { viewModel.exportBackup() },
        onExportBackupToFile = {
            viewModel.exportBackup { json ->
                pendingExportJson = json
                createBackupDocLauncher.launch("personal-os-backup.json")
            }
        },
        onDismissExportedJson = viewModel::dismissExportedBackup,
        onPickBackupFile = { openBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
        onValidateRestoreJson = viewModel::validateBackupForRestore,
        onConfirmRestore = viewModel::confirmRestore,
        onCancelRestore = viewModel::cancelPendingRestore,
        onPickTemplateFile = { openTemplateLauncher.launch(arrayOf("application/json", "text/plain")) },
        onSelectStarterTemplate = viewModel::previewStarterTemplate,
        onPreviewTemplateJson = viewModel::previewTemplateImport,
        onApplyTemplate = viewModel::applyPendingTemplate,
        onCancelTemplate = viewModel::cancelPendingTemplate,
        onSaveLifeVision = viewModel::saveLifeVision,
        onAddPersonalValue = viewModel::addPersonalValue,
        onUpdatePersonalValue = viewModel::updatePersonalValue,
        onArchivePersonalValue = viewModel::archivePersonalValue,
        onSeedLifeDomains = viewModel::seedSuggestedLifeDomains,
        onCreateLifeDomain = { name, mission, description, colorToken ->
            viewModel.saveLifeDomain(name, mission, description, colorToken)
        },
        onUpdateLifeDomain = { domain, newName, newMission, newDesc, newColorToken ->
            viewModel.renameLifeDomain(domain, newName, newMission, newDesc, newColorToken)
        },
        onArchiveLifeDomain = viewModel::archiveLifeDomain,
        onScheduleTimeBlockForDomain = { title, date, startHm, endHm, note, domainId ->
            val zone = ZoneId.systemDefault().id
            val start = UiDateTimeFormatter.parseHourMinuteToEpoch(date, startHm, zone)
            val end = UiDateTimeFormatter.parseHourMinuteToEpoch(date, endHm, zone)
            if (start != null && end != null && end > start) {
                viewModel.scheduleTimeBlockForDomain(title, date, start, end, note, domainId)
            }
        },
        onScheduleTimeBlockSeriesForDomain = viewModel::scheduleTimeBlockSeriesForDomain,
        onCreateTaskForDomain = viewModel::createTaskForDomain,
        onLoadSampleData = viewModel::loadSampleDemoData,
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    themeMode: ThemeMode,
    state: ProfileUiState = ProfileUiState(themeMode = themeMode),
    onSelectThemeMode: (ThemeMode) -> Unit,
    onShowBottomBar: (Boolean) -> Unit = {},
    onSaveLocalProfile: (displayName: String, bio: String, email: String) -> Unit = { _, _, _ -> },
    onSaveAvatarInitial: (String?) -> Unit = {},
    onSignOutLocalSession: () -> Unit = {},
    onCloudSyncInfo: () -> Unit = {},
    onExportBackupToJson: () -> Unit = {},
    onExportBackupToFile: () -> Unit = {},
    onDismissExportedJson: () -> Unit = {},
    onPickBackupFile: () -> Unit = {},
    onValidateRestoreJson: (String) -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onPickTemplateFile: () -> Unit = {},
    onSelectStarterTemplate: (TemplatePayload) -> Unit = {},
    onPreviewTemplateJson: (String) -> Unit = {},
    onApplyTemplate: (ImportConflictStrategy) -> Unit = {},
    onCancelTemplate: () -> Unit = {},
    onSaveLifeVision: (String) -> Unit = {},
    onAddPersonalValue: (title: String, description: String?) -> Unit = { _, _ -> },
    onUpdatePersonalValue: (value: PersonalValue, title: String, description: String?) -> Unit = { _, _, _ -> },
    onArchivePersonalValue: (String) -> Unit = {},
    onSeedLifeDomains: () -> Unit = {},
    onCreateLifeDomain: (name: String, mission: String?, description: String?, colorToken: String?) -> Unit = { _, _, _, _ -> },
    onUpdateLifeDomain: (LifeDomain, String, String?, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onArchiveLifeDomain: (String) -> Unit = {},
    onScheduleTimeBlockForDomain: (
        title: String,
        date: String,
        startHm: String,
        endHm: String,
        note: String?,
        lifeDomainId: String?,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onScheduleTimeBlockSeriesForDomain: (
        title: String,
        baseDate: String,
        startHm: String,
        endHm: String,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onCreateTaskForDomain: (
        title: String,
        priority: TaskPriority,
        deadlineDate: String?,
        description: String?,
        recurrencePattern: RecurrencePattern,
        recurrenceDays: String?,
        lifeDomainId: String?,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onLoadSampleData: () -> Unit = {},
    onClearMessages: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    var currentDestination by remember { mutableStateOf<ProfileDestination>(ProfileDestination.Hub) }
    var showRestorePasteDialog by remember { mutableStateOf(false) }
    var showTemplatePasteDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var scheduleForDomain by remember { mutableStateOf<LifeDomain?>(null) }
    var taskForDomain by remember { mutableStateOf<LifeDomain?>(null) }

    val navigateTo: (ProfileDestination) -> Unit = { target ->
        onClearMessages()
        currentDestination = target
    }

    val navigateBack: () -> Unit = {
        onClearMessages()
        currentDestination = when (currentDestination) {
            is ProfileDestination.DomainDetail -> ProfileDestination.LifeDomains
            ProfileDestination.Hub -> ProfileDestination.Hub
            else -> ProfileDestination.Hub
        }
    }

    LaunchedEffect(currentDestination) {
        onShowBottomBar(currentDestination is ProfileDestination.Hub)
    }

    DisposableEffect(Unit) {
        onDispose { onShowBottomBar(true) }
    }

    BackHandler(enabled = currentDestination !is ProfileDestination.Hub) {
        navigateBack()
    }

    when (val destination = currentDestination) {
        ProfileDestination.Hub -> ProfileHubScreen(
            state = state,
            onToggleNightMode = { enableNight ->
                onSelectThemeMode(if (enableNight) ThemeMode.NIGHT else ThemeMode.LIGHT)
            },
            onNavigate = navigateTo,
            onRequestSignOut = { showSignOutConfirmDialog = true },
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.AccountDetail -> AccountDetailScreen(
            state = state,
            onBack = navigateBack,
            onSaveProfile = onSaveLocalProfile,
            onSaveAvatarInitial = onSaveAvatarInitial,
            onCloudSyncInfo = onCloudSyncInfo,
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.LifeVisionValues -> LifeVisionValuesScreen(
            state = state,
            onBack = navigateBack,
            onSaveVision = onSaveLifeVision,
            onAddValue = onAddPersonalValue,
            onUpdateValue = onUpdatePersonalValue,
            onArchiveValue = onArchivePersonalValue,
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.LifeDomains -> LifeDomainsScreen(
            state = state,
            onBack = navigateBack,
            onAddDomain = { navigateTo(ProfileDestination.DomainDetail(domainId = null)) },
            onSeedDomains = onSeedLifeDomains,
            onOpenDomainDetail = { domain ->
                navigateTo(ProfileDestination.DomainDetail(domainId = domain.id))
            },
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        is ProfileDestination.DomainDetail -> {
            val activeDomainIndex = state.lifeDomains.indexOfFirst { it.id == destination.domainId }
            val activeDomain = activeDomainIndex.takeIf { it >= 0 }?.let { state.lifeDomains[it] }
            DomainDetailScreen(
                domain = activeDomain,
                fallbackColorIndex = if (activeDomainIndex >= 0) activeDomainIndex else state.lifeDomains.size,
                state = state,
                onBack = navigateBack,
                onSave = { name, mission, description, colorToken ->
                    if (activeDomain != null) {
                        onUpdateLifeDomain(activeDomain, name, mission, description, colorToken)
                    } else {
                        onCreateLifeDomain(name, mission, description, colorToken)
                    }
                    currentDestination = ProfileDestination.LifeDomains
                },
                onArchive = { domainId ->
                    onArchiveLifeDomain(domainId)
                    currentDestination = ProfileDestination.LifeDomains
                },
                onScheduleTimeBlockForDomain = { targetDomain -> scheduleForDomain = targetDomain },
                onAddTaskForDomain = { targetDomain -> taskForDomain = targetDomain },
                onClearMessages = onClearMessages,
                modifier = modifier,
            )
        }

        ProfileDestination.BackupRestore -> BackupRestoreDetailScreen(
            state = state,
            onBack = navigateBack,
            onExportBackupToFile = onExportBackupToFile,
            onExportBackupToJson = onExportBackupToJson,
            onPickBackupFile = onPickBackupFile,
            onOpenPasteBackupDialog = { showRestorePasteDialog = true },
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.TemplateImport -> TemplateImportDetailScreen(
            state = state,
            onBack = navigateBack,
            onPickTemplateFile = onPickTemplateFile,
            onOpenPasteTemplateDialog = { showTemplatePasteDialog = true },
            onSelectStarterTemplate = onSelectStarterTemplate,
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.SampleData -> SampleDataDetailScreen(
            state = state,
            onBack = navigateBack,
            onLoadSampleData = onLoadSampleData,
            onClearMessages = onClearMessages,
            modifier = modifier,
        )

        ProfileDestination.About -> AboutPersonalOSScreen(
            onBack = navigateBack,
            modifier = modifier,
        )
    }

    scheduleForDomain?.let { targetDomain ->
        AddScheduleFullScreenSheet(
            defaultDate = LocalDate.now().toString(),
            initialMode = AddScheduleMode.FOCUS_BLOCK,
            initialDomainId = targetDomain.id,
            availableDomains = state.lifeDomains,
            onDismiss = { scheduleForDomain = null },
            onCreateTimeBlock = { title, date, startHm, endHm, _, note, recurrence, recurrenceDays, lifeDomainId, _ ->
                onScheduleTimeBlockSeriesForDomain(
                    title,
                    date,
                    startHm,
                    endHm,
                    note,
                    recurrence,
                    recurrenceDays,
                    lifeDomainId,
                )
                scheduleForDomain = null
            },
        )
    }

    taskForDomain?.let { targetDomain ->
        TaskFormDialog(
            domains = state.lifeDomains,
            initialDomainId = targetDomain.id,
            onDismiss = { taskForDomain = null },
            onConfirm = { title, priority, deadline, desc, recurrence, recurrenceDays, lifeDomainId ->
                onCreateTaskForDomain(title, priority, deadline, desc, recurrence, recurrenceDays, lifeDomainId)
                taskForDomain = null
            },
        )
    }

    if (showSignOutConfirmDialog) {
        SoftConfirmationDialog(
            title = "Sign out local session?",
            message = "Resets your local profile details while keeping all schedules, habits, tasks, goals, and notes safely on this device.",
            confirmLabel = "Sign Out",
            confirmContainerColor = colors.categoryNotes,
            onConfirm = {
                showSignOutConfirmDialog = false
                onSignOutLocalSession()
            },
            onDismiss = { showSignOutConfirmDialog = false },
        )
    }

    state.exportedBackupJson?.let { json ->
        Dialog(
            onDismissRequest = onDismissExportedJson,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GradientModalSurface(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
            ) {
                Column(
                    modifier = Modifier.padding(spacing.space24),
                    verticalArrangement = Arrangement.spacedBy(spacing.space12),
                ) {
                    Text("Exported Backup JSON", style = typography.h4, color = colors.textPrimary)
                    Text(
                        text = json,
                        style = typography.caption,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                    SoftPrimaryButton(
                        text = "Close",
                        onClick = onDismissExportedJson,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showRestorePasteDialog) {
        JsonInputDialog(
            title = "Validate Backup JSON",
            label = "Paste Backup JSON",
            onDismiss = { showRestorePasteDialog = false },
            onSubmit = { raw ->
                onValidateRestoreJson(raw)
                showRestorePasteDialog = false
            },
        )
    }

    state.pendingRestore?.let { pending ->
        val payload = pending.validation.payload
        Dialog(
            onDismissRequest = onCancelRestore,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            GradientModalSurface(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                borderColor = colors.error,
            ) {
                Column(
                    modifier = Modifier.padding(spacing.space24),
                    verticalArrangement = Arrangement.spacedBy(spacing.space12),
                ) {
                    StatusBadge(
                        text = "Destructive Replace",
                        backgroundColor = colors.categoryNotes,
                    )
                    Text(
                        text = "Confirm Destructive Restore",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Restoring replaces current local schedules, habits, tasks, and growth data. " +
                            "A pre-restore safety snapshot is saved automatically.",
                        style = typography.body,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = "Backup: ${payload.tasks.size} tasks · ${payload.timeBlocks.size} blocks · " +
                            "${payload.events.size} events · ${payload.actualActivities.size} activities · " +
                            "${payload.habits.size} habits · ${payload.goals.size} goals",
                        style = typography.caption,
                        color = colors.textPrimary,
                    )
                    if (pending.validation.warnings.isNotEmpty()) {
                        Text(
                            text = "Warnings: ${pending.validation.warnings.joinToString("; ")}",
                            style = typography.caption,
                            color = colors.warning,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        SoftSecondaryButton(
                            text = "Cancel",
                            onClick = onCancelRestore,
                            modifier = Modifier.weight(1f),
                        )
                        SoftToneButton(
                            text = "Replace & Restore",
                            containerColor = colors.categoryNotes,
                            onClick = onConfirmRestore,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    if (showTemplatePasteDialog) {
        JsonInputDialog(
            title = "Preview Template JSON",
            label = "Paste Template JSON",
            onDismiss = { showTemplatePasteDialog = false },
            onSubmit = { raw ->
                onPreviewTemplateJson(raw)
                showTemplatePasteDialog = false
            },
        )
    }

    state.pendingTemplateImport?.let { pending ->
        var strategy by remember { mutableStateOf(ImportConflictStrategy.SKIP_CONFLICTS) }
        val preview = pending.preview
        Dialog(
            onDismissRequest = onCancelTemplate,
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
                    Text(
                        text = "Template Import Preview",
                        style = typography.overline,
                        color = colors.primary,
                    )
                    Text(
                        text = preview.templateName,
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Proposed: ${preview.proposedTimeBlocksCount} timeBlock(s), " +
                            "${preview.proposedTasksCount} task(s), " +
                            "${preview.proposedHabitsCount} habit(s), " +
                            "${preview.proposedGoalsCount} goal(s) (${preview.proposedMilestonesCount} milestone(s)), " +
                            "${preview.proposedLifeDomainsCount} domain(s).",
                        style = typography.body,
                        color = colors.textSecondary,
                    )
                    if (preview.conflicts.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = PersonalOSTheme.shapes.standardCard,
                            color = colors.categoryPersonal,
                            border = BorderStroke(1.dp, colors.warning),
                        ) {
                            Column(
                                modifier = Modifier.padding(spacing.space12),
                                verticalArrangement = Arrangement.spacedBy(spacing.space4),
                            ) {
                                Text(
                                    text = "${preview.conflicts.size} conflict(s) detected: existing records will not be overwritten.",
                                    style = typography.caption,
                                    color = colors.onCategoryChip,
                                )
                                preview.conflicts.take(4).forEach { conflict ->
                                    Text(
                                        text = "• ${conflict.entityType} '${conflict.identifier}': ${conflict.reason}",
                                        style = typography.caption,
                                        color = colors.onCategoryChip,
                                    )
                                }
                            }
                        }
                    }
                    if (preview.warnings.isNotEmpty()) {
                        Text(
                            text = "Warnings: ${preview.warnings.joinToString("; ")}",
                            style = typography.caption,
                            color = colors.warning,
                        )
                    }
                    SegmentedPillRow(
                        options = listOf(
                            ImportConflictStrategy.SKIP_CONFLICTS to "Skip Conflicts",
                            ImportConflictStrategy.IMPORT_AS_NEW to "Import as New",
                        ),
                        selected = strategy,
                        onSelect = { strategy = it },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        SoftSecondaryButton(
                            text = "Cancel",
                            onClick = onCancelTemplate,
                            modifier = Modifier.weight(1f),
                        )
                        SoftAccentButton(
                            text = "Apply Import",
                            onClick = { onApplyTemplate(strategy) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileHubScreen(
    state: ProfileUiState,
    onToggleNightMode: (Boolean) -> Unit,
    onNavigate: (ProfileDestination) -> Unit,
    onRequestSignOut: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography
    val isNight = colors.isNight

    val heroBrush = if (isNight) {
        colors.heroCardBrush
    } else {
        Brush.verticalGradient(
            0.0f to OceanBlueGradientEndLight,
            1.0f to OceanBlueDeepLight,
        )
    }
    val heroBorder = if (isNight) colors.heroCardBorder else OceanBlueGradientEndLight
    val avatarBg = if (isNight) SkyBluePrimaryNight else colors.elevatedSurface
    val avatarText = if (isNight) DeepNavyBackgroundNight else DeepNavyText
    val heroNameColor = if (isNight) colors.textPrimary else SurfaceWhite
    val heroSubtitleColor = if (isNight) colors.textSecondary else colors.elevatedSurface
    val heroPillBg = if (isNight) DeepNavyBackgroundNight else ProfileHeroPillLight
    val heroPillBorder = if (isNight) BorderStroke(1.dp, colors.heroCardBorder) else null
    val heroPillText = if (isNight) SkyBluePrimaryNight else SurfaceWhite

    val backupChipBg = if (isNight) SkyBluePrimaryNight else colors.elevatedSurface
    val backupIconTint = if (isNight) DeepNavyBackgroundNight else DeepNavyText
    val aboutChipBg = if (isNight) colors.elevatedSurface else ProfileAboutChipLight
    val signOutBorder = if (isNight) SignOutBorderNight else SignOutBorderLight
    val listState = rememberLazyListState()

    LaunchedEffect(state.statusMessage, state.errorMessage, state.infoMessage) {
        if (state.statusMessage != null || state.errorMessage != null || state.infoMessage != null) {
            listState.animateScrollToItem(0)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(colors.pageBackgroundBrush)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = spacing.pageHorizontalPadding,
            end = spacing.pageHorizontalPadding,
            top = 12.dp,
            bottom = 116.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.nav_profile),
                    style = typography.h1.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Personal workspace, stored locally",
                    style = typography.caption,
                    color = colors.textSecondary,
                )
            }
        }

        if (state.errorMessage != null || state.statusMessage != null || state.infoMessage != null) {
            item {
                ProfileStatusBanners(
                    state = state,
                    onClearMessages = onClearMessages,
                )
            }
        }

        item {
            val heroShape = RoundedCornerShape(24.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .clickable(role = Role.Button) { onNavigate(ProfileDestination.AccountDetail) },
                shape = heroShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, heroBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(brush = heroBrush, shape = heroShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(avatarBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.avatarInitial,
                            style = typography.h4.copy(fontWeight = FontWeight.Bold),
                            color = avatarText,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = state.displayName,
                            style = typography.label.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                            color = heroNameColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (state.isLocalSessionSignedOut) {
                                "Signed out · Tap to set up"
                            } else {
                                "Local · Sync soon"
                            },
                            style = typography.caption,
                            color = heroSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        modifier = Modifier.height(28.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = heroPillBg,
                        border = heroPillBorder,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Account",
                                style = typography.overline.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp,
                                ),
                                color = heroPillText,
                                maxLines = 1,
                            )
                        }
                    }

                    Icon(
                        painter = painterResource(R.drawable.ic_profile_chevron_right),
                        contentDescription = null,
                        tint = heroPillText,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        item {
            val cardShape = RoundedCornerShape(20.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
                    .clip(cardShape)
                    .toggleable(
                        value = isNight,
                        role = Role.Switch,
                        onValueChange = onToggleNightMode,
                    ),
                shape = cardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProfileMenuIconChip(
                        iconRes = R.drawable.ic_profile_moon,
                        backgroundColor = colors.categoryLearning,
                        iconTint = DeepNavyText,
                    )
                    Text(
                        text = "Night Mode",
                        style = typography.label.copy(fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    NightModeTogglePill(checked = isNight)
                }
            }
        }

        item {
            ProfileSectionOverline(
                text = "Life Direction",
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            ProfileRoundedCard {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                    ProfileMenuRow(
                        title = "Life Vision & Values",
                        iconRes = R.drawable.ic_profile_vision,
                        chipBackground = colors.categoryWellbeing,
                        iconTint = DeepNavyText,
                        onClick = { onNavigate(ProfileDestination.LifeVisionValues) },
                    )
                    ProfileSubtleDivider()
                    ProfileMenuRow(
                        title = "Life Domains",
                        iconRes = R.drawable.ic_profile_domains,
                        chipBackground = colors.categoryPersonal,
                        iconTint = DeepNavyText,
                        trailingBadgeText = "${state.lifeDomains.size} active",
                        onClick = { onNavigate(ProfileDestination.LifeDomains) },
                    )
                }
            }
        }

        item {
            ProfileSectionOverline(
                text = "Data & Workspace",
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            ProfileRoundedCard {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                    ProfileMenuRow(
                        title = "Backup & Restore",
                        iconRes = R.drawable.ic_profile_backup,
                        chipBackground = backupChipBg,
                        iconTint = backupIconTint,
                        onClick = { onNavigate(ProfileDestination.BackupRestore) },
                    )
                    ProfileSubtleDivider()
                    ProfileMenuRow(
                        title = "Template Import",
                        iconRes = R.drawable.ic_profile_templates,
                        chipBackground = colors.categoryNotes,
                        iconTint = DeepNavyText,
                        onClick = { onNavigate(ProfileDestination.TemplateImport) },
                    )
                    ProfileSubtleDivider()
                    ProfileMenuRow(
                        title = "Sample Data",
                        iconRes = R.drawable.ic_profile_sample,
                        chipBackground = colors.categoryLearning,
                        iconTint = DeepNavyText,
                        onClick = { onNavigate(ProfileDestination.SampleData) },
                    )
                }
            }
        }

        item {
            ProfileRoundedCard(
                onClick = { onNavigate(ProfileDestination.About) },
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                    ProfileMenuRow(
                        title = "About Personal OS",
                        iconRes = R.drawable.ic_profile_info,
                        chipBackground = aboutChipBg,
                        iconTint = colors.textPrimary,
                        onClick = { onNavigate(ProfileDestination.About) },
                    )
                }
            }
        }

        item {
            val signOutShape = RoundedCornerShape(16.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(signOutShape)
                    .clickable(role = Role.Button, onClick = onRequestSignOut),
                shape = signOutShape,
                color = colors.surface,
                border = BorderStroke(1.dp, signOutBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_profile_signout),
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Sign Out (Local Session)",
                        style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.error,
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Personal OS v0.1 · Offline-first",
                    style = typography.overline.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                    ),
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ProfileMenuIconChip(
    @DrawableRes iconRes: Int,
    backgroundColor: Color,
    iconTint: Color,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ProfileMenuRow(
    title: String,
    @DrawableRes iconRes: Int,
    chipBackground: Color,
    iconTint: Color,
    onClick: () -> Unit,
    trailingBadgeText: String? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileMenuIconChip(
            iconRes = iconRes,
            backgroundColor = chipBackground,
            iconTint = iconTint,
        )
        Text(
            text = title,
            style = typography.label.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (!trailingBadgeText.isNullOrBlank()) {
            Text(
                text = trailingBadgeText,
                style = typography.caption.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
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
private fun JsonInputDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    var rawText by remember { mutableStateOf("") }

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
                Text(title, style = typography.h4, color = colors.textPrimary)
                SoftOutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = label,
                    singleLine = false,
                    minLines = 5,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Continue",
                        enabled = rawText.isNotBlank(),
                        onClick = { onSubmit(rawText) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
