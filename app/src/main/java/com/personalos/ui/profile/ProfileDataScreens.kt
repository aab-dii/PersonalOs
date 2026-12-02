package com.personalos.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.personalos.core.design.theme.DeepNavyText
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.template.StarterTemplates
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge

@Composable
internal fun BackupRestoreDetailScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onExportBackupToFile: () -> Unit,
    onExportBackupToJson: () -> Unit,
    onPickBackupFile: () -> Unit,
    onOpenPasteBackupDialog: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    ProfileDetailScaffold(
        title = "Backup & Restore",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        modifier = modifier,
    ) {
        ProfileRoundedCard(
            containerColor = colors.elevatedSurface,
            borderColor = colors.border,
            cornerRadiusDp = 16,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Room Schema v8 · JSON Backup",
                    style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = profileAccentTextColor(),
                )
                Text(
                    text = "All schedules, tasks, habits, and reflections remain offline on your device.",
                    style = typography.caption,
                    color = if (colors.isNight) colors.textPrimary else colors.textSecondary,
                )
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Export Data",
                    style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Create a full local JSON snapshot you can save anywhere.",
                    style = typography.body.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Restore Data",
                    style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Validate and replace local records from a saved backup file or JSON.",
                    style = typography.body.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SoftSecondaryButton(
                        text = "Restore File",
                        onClick = onPickBackupFile,
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "Paste JSON",
                        onClick = onOpenPasteBackupDialog,
                        modifier = Modifier.weight(1f),
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.categoryPersonal,
                ) {
                    Text(
                        text = "Safety snapshot: an automatic backup is saved before any restore runs.",
                        style = typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = DeepNavyText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun TemplateImportDetailScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onPickTemplateFile: () -> Unit,
    onOpenPasteTemplateDialog: () -> Unit,
    onSelectStarterTemplate: (TemplatePayload) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    ProfileDetailScaffold(
        title = "Template Import",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        modifier = modifier,
    ) {
        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Custom JSON Template",
                    style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Import recurring TimeBlocks, Tasks, Habits, Goals, and Life Domains without overwriting existing items.",
                    style = typography.body.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProfileAccentFilledButton(
                        text = "Import File",
                        onClick = onPickTemplateFile,
                        fontSizeSp = 13,
                        modifier = Modifier.weight(1f),
                    )
                    SoftSecondaryButton(
                        text = "Paste JSON",
                        onClick = onOpenPasteTemplateDialog,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Text(
            text = "1-Click Starter Packs",
            style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )

        StarterTemplates.all.forEach { preset ->
            ProfileRoundedCard(
                cornerRadiusDp = 18,
                onClick = { onSelectStarterTemplate(preset) },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = preset.templateName,
                            style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        StatusBadge(
                            text = "Preview",
                            backgroundColor = colors.categoryPersonal,
                            contentColor = colors.onCategoryChip,
                        )
                    }
                    Text(
                        text = "${preset.timeBlocks.size} TimeBlocks · ${preset.tasks.size} Tasks · " +
                            "${preset.habits.size} Habits · ${preset.goals.size} Goal",
                        style = typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = profileAccentTextColor(),
                    )
                }
            }
        }

        Text(
            text = "Preview lets you resolve conflicts before applying any template.",
            style = typography.caption,
            color = colors.textSecondary,
        )
    }
}
