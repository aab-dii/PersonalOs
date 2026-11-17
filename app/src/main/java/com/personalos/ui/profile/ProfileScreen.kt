package com.personalos.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personalos.R
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.ThemeMode
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.ui.components.SectionHeader
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton

@Composable
fun ProfileRoute(
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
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
        onPreviewTemplateJson = viewModel::previewTemplateImport,
        onApplyTemplate = viewModel::applyPendingTemplate,
        onCancelTemplate = viewModel::cancelPendingTemplate,
        onSaveLifeVision = viewModel::saveLifeVision,
        onAddPersonalValue = viewModel::addPersonalValue,
        onArchivePersonalValue = viewModel::archivePersonalValue,
        onSeedLifeDomains = viewModel::seedSuggestedLifeDomains,
        onCreateLifeDomain = viewModel::saveLifeDomain,
        onUpdateLifeDomain = viewModel::renameLifeDomain,
        onArchiveLifeDomain = viewModel::archiveLifeDomain,
        onClearMessages = viewModel::clearMessages,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    themeMode: ThemeMode,
    state: ProfileUiState = ProfileUiState(themeMode = themeMode),
    onSelectThemeMode: (ThemeMode) -> Unit,
    onExportBackupToJson: () -> Unit = {},
    onExportBackupToFile: () -> Unit = {},
    onDismissExportedJson: () -> Unit = {},
    onPickBackupFile: () -> Unit = {},
    onValidateRestoreJson: (String) -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onPickTemplateFile: () -> Unit = {},
    onPreviewTemplateJson: (String) -> Unit = {},
    onApplyTemplate: (ImportConflictStrategy) -> Unit = {},
    onCancelTemplate: () -> Unit = {},
    onSaveLifeVision: (String) -> Unit = {},
    onAddPersonalValue: (title: String, description: String?) -> Unit = { _, _ -> },
    onArchivePersonalValue: (String) -> Unit = {},
    onSeedLifeDomains: () -> Unit = {},
    onCreateLifeDomain: (name: String, description: String?) -> Unit = { _, _ -> },
    onUpdateLifeDomain: (LifeDomain, String, String?) -> Unit = { _, _, _ -> },
    onArchiveLifeDomain: (String) -> Unit = {},
    onClearMessages: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    var showRestorePasteDialog by remember { mutableStateOf(false) }
    var showTemplatePasteDialog by remember { mutableStateOf(false) }
    var showVisionDialog by remember { mutableStateOf(false) }
    var showAddValueDialog by remember { mutableStateOf(false) }
    var editingDomain by remember { mutableStateOf<LifeDomain?>(null) }
    var showNewDomainDialog by remember { mutableStateOf(false) }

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
                overline = stringResource(R.string.profile_placeholder_subtitle),
                title = stringResource(R.string.nav_profile),
            )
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
                    Text(text = status, style = typography.body, color = colors.textPrimary)
                    SoftSecondaryButton(text = "OK", onClick = onClearMessages)
                }
            }
        }

        item {
            SoftMinimalCard {
                Text(
                    text = "Appearance",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Powder Blue Light and Midnight Blue Night themes. Defaults to System Default.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
                SegmentedPillRow(
                    options = listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.NIGHT to "Night",
                    ),
                    selected = themeMode,
                    onSelect = onSelectThemeMode,
                )
            }
        }

        item {
            LifeVisionAndValuesCard(
                lifeVision = state.lifeVision,
                values = state.personalValues,
                onEditVision = { showVisionDialog = true },
                onAddValue = { showAddValueDialog = true },
                onArchiveValue = onArchivePersonalValue,
            )
        }

        item {
            LifeDomainsCard(
                domains = state.lifeDomains,
                onSeedSuggested = onSeedLifeDomains,
                onAddDomain = { showNewDomainDialog = true },
                onEditDomain = { editingDomain = it },
                onArchiveDomain = onArchiveLifeDomain,
            )
        }

        item {
            SoftMinimalCard {
                Text(
                    text = "Backup & Restore",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Export a versioned local JSON backup or restore data with pre-restore validation and confirmation.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftPrimaryButton(
                        text = "Export File",
                        onClick = onExportBackupToFile,
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "Preview JSON",
                        onClick = onExportBackupToJson,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(
                        text = "Restore File",
                        onClick = onPickBackupFile,
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "Paste Backup JSON",
                        onClick = { showRestorePasteDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            SoftMinimalCard {
                Text(
                    text = "Template Import",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Import structured Habits and Tasks templates with conflict preview. Existing user data is preserved.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftPrimaryButton(
                        text = "Import File",
                        onClick = onPickTemplateFile,
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "Paste Template JSON",
                        onClick = { showTemplatePasteDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item {
            SoftMinimalCard(containerColor = colors.elevatedSurface) {
                Text(
                    text = "Personal-first & Offline-first",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "All schedules, habits, tasks, and activity logs stay locally on this device.",
                    style = typography.body,
                    color = colors.textSecondary,
                )
            }
        }
    }

    state.exportedBackupJson?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExportedJson,
            title = { Text("Exported Backup JSON") },
            text = {
                Text(
                    text = json,
                    style = typography.caption,
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissExportedJson) { Text("Close") }
            },
        )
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
        AlertDialog(
            onDismissRequest = onCancelRestore,
            title = { Text("Confirm Destructive Restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Restoring replaces current local schedules, habits, tasks, and activities. " +
                            "A pre-restore safety snapshot will be saved automatically.",
                        style = typography.body,
                    )
                    Text(
                        text = "Backup contains: ${payload.tasks.size} tasks, ${payload.timeBlocks.size} time blocks, " +
                            "${payload.events.size} events, ${payload.actualActivities.size} activities, " +
                            "${payload.habits.size} habits, ${payload.habitLogs.size} habit logs.",
                        style = typography.caption,
                    )
                    if (pending.validation.warnings.isNotEmpty()) {
                        Text(
                            text = "Warnings: ${pending.validation.warnings.joinToString("; ")}",
                            style = typography.caption,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmRestore) { Text("Replace & Restore") }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) { Text("Cancel") }
            },
        )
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
        AlertDialog(
            onDismissRequest = onCancelTemplate,
            title = { Text("Preview: ${preview.templateName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Proposed: ${preview.proposedHabitsCount} habit(s), ${preview.proposedTasksCount} task(s).",
                        style = typography.body,
                    )
                    Text(
                        text = "Conflicts detected: ${preview.conflicts.size}",
                        style = typography.label,
                    )
                    preview.conflicts.take(4).forEach { conflict ->
                        Text(
                            text = "• ${conflict.entityType} '${conflict.identifier}': ${conflict.reason}",
                            style = typography.caption,
                        )
                    }
                    if (preview.warnings.isNotEmpty()) {
                        Text(
                            text = "Warnings: ${preview.warnings.joinToString("; ")}",
                            style = typography.caption,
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
                }
            },
            confirmButton = {
                TextButton(onClick = { onApplyTemplate(strategy) }) { Text("Apply Import") }
            },
            dismissButton = {
                TextButton(onClick = onCancelTemplate) { Text("Cancel") }
            },
        )
    }

    if (showVisionDialog) {
        LifeVisionDialog(
            initialVision = state.lifeVision,
            onDismiss = { showVisionDialog = false },
            onSave = { statement ->
                onSaveLifeVision(statement)
                showVisionDialog = false
            },
        )
    }

    if (showAddValueDialog) {
        PersonalValueDialog(
            onDismiss = { showAddValueDialog = false },
            onSave = { title, description ->
                onAddPersonalValue(title, description)
                showAddValueDialog = false
            },
        )
    }

    if (showNewDomainDialog || editingDomain != null) {
        LifeDomainDialog(
            initialDomain = editingDomain,
            onDismiss = {
                showNewDomainDialog = false
                editingDomain = null
            },
            onSave = { name, description ->
                val target = editingDomain
                if (target != null) {
                    onUpdateLifeDomain(target, name, description)
                } else {
                    onCreateLifeDomain(name, description)
                }
                showNewDomainDialog = false
                editingDomain = null
            },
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
    var rawText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text(label) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 240.dp),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(rawText) },
                enabled = rawText.isNotBlank(),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
