package com.personalos.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.personalos.core.design.theme.DeepNavyBackgroundNight
import com.personalos.core.design.theme.DeepNavyText
import com.personalos.core.design.theme.OceanBlueGradientEndLight
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.SkyBluePrimaryNight
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge

@Composable
internal fun AccountDetailScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onSaveProfile: (displayName: String, bio: String, email: String) -> Unit,
    onSaveAvatarInitial: (String?) -> Unit,
    onCloudSyncInfo: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    var displayNameInput by remember(state.displayName) { mutableStateOf(state.displayName) }
    var bioInput by remember(state.bio) { mutableStateOf(state.bio) }
    var emailInput by remember(state.email) { mutableStateOf(state.email) }
    var showAvatarDialog by remember { mutableStateOf(false) }

    val avatarBg = colors.elevatedSurface
    val avatarBorder = if (colors.isNight) SkyBluePrimaryNight else OceanBlueGradientEndLight
    val avatarTextColor = if (colors.isNight) SkyBluePrimaryNight else DeepNavyText
    val connectBg = if (colors.isNight) DeepNavyBackgroundNight else colors.background

    ProfileDetailScaffold(
        title = "Account",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        imeAware = true,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { showAvatarDialog = true },
                shape = CircleShape,
                color = avatarBg,
                border = BorderStroke(2.dp, avatarBorder),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = state.avatarInitial,
                        style = typography.h1.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                        color = avatarTextColor,
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { showAvatarDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Change Initial or Photo",
                        style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = profileAccentTextColor(),
                    )
                }
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileLabeledInput(
                    label = "Display Name",
                    value = displayNameInput,
                    onValueChange = { displayNameInput = it },
                    placeholder = "Your name or alias",
                    isValueMediumWeight = true,
                )
                ProfileLabeledInput(
                    label = "Bio / Focus Note",
                    value = bioInput,
                    onValueChange = { bioInput = it },
                    placeholder = "Intentional living, steady growth",
                    singleLine = false,
                    minLines = 2,
                )
                ProfileLabeledInput(
                    label = "Email (Future Sync)",
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    placeholder = "Optional, add later when sync launches",
                )
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Local Workspace",
                            style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "All data stored locally on device",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    StatusBadge(
                        text = "Active",
                        backgroundColor = colors.categoryWellbeing,
                        contentColor = colors.onCategoryChip,
                    )
                }

                ProfileSubtleDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Cloud Sync & Upgrade",
                            style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Multi-device backup slot reserved",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                    StatusBadge(
                        text = "Coming soon",
                        backgroundColor = colors.categoryPersonal,
                        contentColor = colors.onCategoryChip,
                    )
                }

                // TODO(cloud-sync): Replace info prompt with cloud account linking once sync ships after MVP.
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onCloudSyncInfo),
                    shape = RoundedCornerShape(14.dp),
                    color = connectBg,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Connect Cloud Account (Coming soon)",
                            style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }

        SoftPrimaryButton(
            text = "Save Profile",
            onClick = { onSaveProfile(displayNameInput, bioInput, emailInput) },
            enabled = displayNameInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (showAvatarDialog) {
        AvatarInitialDialog(
            currentOverride = state.avatarInitialOverride.orEmpty(),
            fallbackInitial = state.displayName.trim().firstOrNull()?.uppercase() ?: "P",
            onDismiss = { showAvatarDialog = false },
            onSave = { newInitial ->
                onSaveAvatarInitial(newInitial)
                showAvatarDialog = false
            },
        )
    }
}

@Composable
private fun AvatarInitialDialog(
    currentOverride: String,
    fallbackInitial: String,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    var initialInput by remember(currentOverride) { mutableStateOf(currentOverride) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = PersonalOSTheme.shapes.largeCard,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Avatar Initial",
                    style = typography.h4,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Set up to 2 monogram letters for your local profile badge. Photo upload arrives with Cloud Sync (Coming soon).",
                    style = typography.caption,
                    color = colors.textSecondary,
                )
                ProfileLabeledInput(
                    label = "Monogram Initial (Optional)",
                    value = initialInput,
                    onValueChange = { raw ->
                        initialInput = raw.filter { it.isLetterOrDigit() }.take(2).uppercase()
                    },
                    placeholder = "Auto ($fallbackInitial)",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SoftSecondaryButton(
                        text = "Use Auto",
                        onClick = { onSave(null) },
                        modifier = Modifier.weight(1f),
                    )
                    SoftPrimaryButton(
                        text = "Apply",
                        onClick = { onSave(initialInput.ifBlank { null }) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun SampleDataDetailScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    val includedModules = remember {
        listOf(
            "Schedules & recurring TimeBlocks",
            "Daily Habits & Target History",
            "Prioritized Tasks",
            "Goals & Milestones",
            "Journal & Structured Reflections",
            "Learning Topics & Skills",
        )
    }

    ProfileDetailScaffold(
        title = "Sample Data",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        bottomBar = {
            ProfileAccentFilledButton(
                text = "Load Sample Data",
                onClick = onLoadSampleData,
            )
        },
        modifier = modifier,
    ) {
        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Explore With Sample Workspace",
                    style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Load realistic offline schedules, habits, tasks, goals, and notes to explore Personal OS. Running this again will not duplicate existing sample items.",
                    style = typography.body.copy(fontSize = 13.sp),
                    color = colors.textSecondary,
                )
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Included Modules",
                    style = typography.label.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                includedModules.forEach { moduleName ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.categoryWellbeing),
                        )
                        Text(
                            text = moduleName,
                            style = typography.body.copy(fontSize = 13.sp),
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.categoryWellbeing,
        ) {
            Text(
                text = "Ready: safe to run alongside your existing records.",
                style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = DeepNavyText,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
internal fun AboutPersonalOSScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    ProfileDetailScaffold(
        title = "About Personal OS",
        state = ProfileUiState(),
        onBack = onBack,
        onClearMessages = {},
        modifier = modifier,
    ) {
        ProfileRoundedCard(
            containerColor = colors.elevatedSurface,
            borderColor = profileHighlightedBorderColor(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = profileAccentFillColor(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "PO",
                            style = typography.h3.copy(fontWeight = FontWeight.Bold),
                            color = profileOnAccentColor(),
                        )
                    }
                }
                Text(
                    text = "Personal OS",
                    style = typography.h3.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Version 0.1 · Local-First Android MVP",
                    style = typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                )
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Core Principles",
                    style = typography.label.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                PrincipleItem(
                    title = "Offline-first by design",
                    description = "Local SQLite workspace works reliably with zero internet or cloud lock-in.",
                )
                PrincipleItem(
                    title = "Flexible structure",
                    description = "Link tasks or logs to goals and domains only when it adds clarity.",
                )
                PrincipleItem(
                    title = "Progress over perfection",
                    description = "Calm daily planning without punitive streaks.",
                )
            }
        }

        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                TechSpecRow(label = "Database Schema", value = "Room v8")
                ProfileSubtleDivider()
                TechSpecRow(label = "Backup Format", value = "JSON v1 (v8)")
                ProfileSubtleDivider()
                TechSpecRow(label = "Design System", value = "Fresh Soft Minimal")
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun PrincipleItem(
    title: String,
    description: String,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
        Text(
            text = description,
            style = typography.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun TechSpecRow(
    label: String,
    value: String,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = colors.textSecondary,
        )
        Text(
            text = value,
            style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary,
        )
    }
}
