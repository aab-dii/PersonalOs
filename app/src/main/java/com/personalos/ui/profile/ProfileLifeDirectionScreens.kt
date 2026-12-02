package com.personalos.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.personalos.R
import com.personalos.core.design.theme.ButterCategory
import com.personalos.core.design.theme.LavenderCategory
import com.personalos.core.design.theme.MintCategory
import com.personalos.core.design.theme.OceanBluePrimary
import com.personalos.core.design.theme.PeachCategory
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.core.design.theme.SkyBluePrimaryNight
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.ui.components.SoftButtonSize
import com.personalos.ui.components.SoftConfirmationDialog
import com.personalos.ui.components.SoftOutlinedTextField
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.SoftToneButton
import com.personalos.ui.components.StatusBadge
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val visionUpdatedFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

internal data class DomainColorOption(
    val token: String,
    val label: String,
    val lightColor: Color,
    val nightColor: Color,
)

private val domainColorOptions = listOf(
    DomainColorOption("ocean", "Ocean", OceanBluePrimary, SkyBluePrimaryNight),
    DomainColorOption("mint", "Mint", MintCategory, MintCategory),
    DomainColorOption("butter", "Butter", ButterCategory, ButterCategory),
    DomainColorOption("lavender", "Lavender", LavenderCategory, LavenderCategory),
    DomainColorOption("peach", "Peach", PeachCategory, PeachCategory),
)

internal fun defaultColorTokenForDomain(
    name: String,
    fallbackIndex: Int,
): String {
    return when (name.trim().lowercase()) {
        "career & professional" -> "ocean"
        "knowledge & intellectual growth" -> "lavender"
        "financial independence" -> "butter"
        "physical & mental wellbeing" -> "mint"
        "spirituality & character" -> "peach"
        "family & relationships" -> "ocean"
        "personal development & lifestyle" -> "mint"
        "contribution & legacy" -> "lavender"
        else -> domainColorOptions[fallbackIndex.mod(domainColorOptions.size)].token
    }
}

@Composable
internal fun resolveDomainColor(
    domain: LifeDomain,
    fallbackIndex: Int,
): Color {
    val isNight = PersonalOSTheme.colors.isNight
    val token = domain.colorToken ?: defaultColorTokenForDomain(domain.name, fallbackIndex)
    val match = domainColorOptions.firstOrNull { it.token == token }
        ?: domainColorOptions[fallbackIndex.mod(domainColorOptions.size)]
    return if (isNight) match.nightColor else match.lightColor
}

@Composable
internal fun LifeVisionValuesScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onSaveVision: (String) -> Unit,
    onAddValue: (title: String, description: String?) -> Unit,
    onUpdateValue: (value: PersonalValue, title: String, description: String?) -> Unit,
    onArchiveValue: (String) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    var showVisionDialog by remember { mutableStateOf(false) }
    var showAddValueDialog by remember { mutableStateOf(false) }
    var editingValue by remember { mutableStateOf<PersonalValue?>(null) }

    val formattedUpdatedLabel = remember(state.lifeVision, state.lifeVisionUpdatedAt) {
        if (state.lifeVision.isNotBlank() && state.lifeVisionUpdatedAt != null) {
            val formattedDate = Instant.ofEpochMilli(state.lifeVisionUpdatedAt)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(visionUpdatedFormatter)
            "Updated $formattedDate"
        } else {
            "Optional personal compass"
        }
    }

    val tagPalette = listOf(
        colors.categoryWellbeing,
        colors.categoryLearning,
        colors.categoryPersonal,
    )

    ProfileDetailScaffold(
        title = "Life Vision & Values",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        trailing = {
            SoftSecondaryButton(
                text = "Edit",
                onClick = { showVisionDialog = true },
                size = SoftButtonSize.COMPACT,
            )
        },
        modifier = modifier,
    ) {
        ProfileRoundedCard(
            containerColor = colors.elevatedSurface,
            borderColor = profileHighlightedBorderColor(),
            onClick = { showVisionDialog = true },
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "PERSONAL VISION",
                    style = typography.overline,
                    color = profileAccentTextColor(),
                )
                Text(
                    text = state.lifeVision.ifBlank {
                        "Clarify your direction whenever helpful, never required to plan your day."
                    },
                    style = typography.body.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = if (state.lifeVision.isBlank()) FontWeight.Normal else FontWeight.Medium,
                    ),
                    color = if (state.lifeVision.isBlank()) colors.textSecondary else colors.textPrimary,
                )
                Text(
                    text = formattedUpdatedLabel,
                    style = typography.caption,
                    color = colors.textSecondary,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Values & Principles (${state.personalValues.size})",
                style = typography.label.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            SoftPrimaryButton(
                text = "+ Add Value",
                onClick = { showAddValueDialog = true },
                size = SoftButtonSize.COMPACT,
            )
        }

        if (state.personalValues.isEmpty()) {
            ProfileRoundedCard(cornerRadiusDp = 18) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "No Values Added Yet",
                        style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Add guiding values when you want a gentle reminder of what matters most.",
                        style = typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            state.personalValues.forEachIndexed { idx, value ->
                val tagLabel = when (value.id) {
                    "demo-val-clarity" -> "Focus"
                    "demo-val-consistency" -> "Rhythm"
                    "demo-val-autonomy" -> "Agency"
                    else -> "Principle"
                }
                val tagColor = tagPalette[idx % tagPalette.size]

                ProfileRoundedCard(
                    cornerRadiusDp = 18,
                    onClick = { editingValue = value },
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
                                text = value.title,
                                style = typography.label.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            StatusBadge(
                                text = tagLabel,
                                backgroundColor = tagColor,
                                contentColor = colors.onCategoryChip,
                            )
                        }
                        value.description?.let { desc ->
                            Text(
                                text = desc,
                                style = typography.body.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Optional: edit or archive values anytime without affecting logs.",
            style = typography.caption,
            color = colors.textSecondary,
        )
    }

    if (showVisionDialog) {
        LifeVisionDialog(
            initialVision = state.lifeVision,
            onDismiss = { showVisionDialog = false },
            onSave = { statement ->
                onSaveVision(statement)
                showVisionDialog = false
            },
        )
    }

    if (showAddValueDialog || editingValue != null) {
        val currentTarget = editingValue
        PersonalValueDialog(
            initialValue = currentTarget,
            onDismiss = {
                showAddValueDialog = false
                editingValue = null
            },
            onSave = { title, description ->
                if (currentTarget != null) {
                    onUpdateValue(currentTarget, title, description)
                } else {
                    onAddValue(title, description)
                }
                showAddValueDialog = false
                editingValue = null
            },
            onArchive = if (currentTarget != null) {
                {
                    onArchiveValue(currentTarget.id)
                    editingValue = null
                }
            } else {
                null
            },
        )
    }
}

@Composable
internal fun LifeDomainsScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onAddDomain: () -> Unit,
    onSeedDomains: () -> Unit,
    onOpenDomainDetail: (LifeDomain) -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    ProfileDetailScaffold(
        title = "Life Domains",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        contentSpacingDp = 12,
        trailing = {
            SoftPrimaryButton(
                text = "+ Domain",
                onClick = onAddDomain,
                size = SoftButtonSize.COMPACT,
            )
        },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${state.lifeDomains.size} active domains",
                style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
            )
            Surface(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onSeedDomains),
                shape = RoundedCornerShape(12.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Seed 8 Domains",
                        style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = profileAccentTextColor(),
                    )
                }
            }
        }

        if (state.lifeDomains.isEmpty()) {
            ProfileRoundedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "No Active Life Domains",
                        style = typography.label.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Use Seed 8 Domains to start from core life areas, or tap + Domain to create your own.",
                        style = typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            ProfileRoundedCard {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    state.lifeDomains.forEachIndexed { index, domain ->
                        val dotColor = resolveDomainColor(domain, index)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp)
                                .clickable(role = Role.Button) { onOpenDomainDetail(domain) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = domain.name,
                                    style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Mission: ${domain.mission ?: "Not set yet"}",
                                    style = typography.caption.copy(fontSize = 11.sp),
                                    color = if (domain.mission.isNullOrBlank()) colors.textSecondary else profileAccentTextColor(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_profile_chevron_right),
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (index < state.lifeDomains.lastIndex) {
                            ProfileSubtleDivider()
                        }
                    }
                }
            }
        }

        Text(
            text = "Domains are optional. Link tasks or goals only when helpful.",
            style = typography.caption,
            color = colors.textSecondary,
        )
    }
}

@Composable
internal fun DomainDetailScreen(
    domain: LifeDomain?,
    fallbackColorIndex: Int,
    state: ProfileUiState,
    onBack: () -> Unit,
    onSave: (name: String, mission: String?, description: String?, colorToken: String) -> Unit,
    onArchive: (String) -> Unit,
    onClearMessages: () -> Unit,
    onScheduleTimeBlockForDomain: ((LifeDomain) -> Unit)? = null,
    onAddTaskForDomain: ((LifeDomain) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography

    val initialColor = domain?.colorToken
        ?: defaultColorTokenForDomain(domain?.name.orEmpty(), fallbackColorIndex)

    var nameInput by remember(domain?.id) { mutableStateOf(domain?.name.orEmpty()) }
    var missionInput by remember(domain?.id) { mutableStateOf(domain?.mission.orEmpty()) }
    var descriptionInput by remember(domain?.id) { mutableStateOf(domain?.description.orEmpty()) }
    var selectedColorToken by remember(domain?.id) { mutableStateOf(initialColor) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    ProfileDetailScaffold(
        title = if (domain == null) "New Domain" else "Domain Detail",
        state = state,
        onBack = onBack,
        onClearMessages = onClearMessages,
        imeAware = true,
        trailing = if (domain != null) {
            {
                SoftToneButton(
                    text = "Archive",
                    containerColor = colors.categoryNotes,
                    onClick = { showArchiveConfirm = true },
                    size = SoftButtonSize.COMPACT,
                )
            }
        } else {
            null
        },
        bottomBar = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SoftSecondaryButton(
                    text = "Cancel",
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                )
                SoftPrimaryButton(
                    text = if (domain == null) "Create Domain" else "Save Changes",
                    enabled = nameInput.isNotBlank(),
                    onClick = {
                        onSave(
                            nameInput.trim(),
                            missionInput.trim().ifBlank { null },
                            descriptionInput.trim().ifBlank { null },
                            selectedColorToken,
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        },
        modifier = modifier,
    ) {
        ProfileRoundedCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileLabeledInput(
                    label = "Domain Name",
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    placeholder = "e.g., Career & Professional",
                    isValueMediumWeight = true,
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "COLOR TAG",
                        style = typography.overline,
                        color = colors.textSecondary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        domainColorOptions.forEach { option ->
                            val isSelected = selectedColorToken == option.token
                            val swatchColor = if (colors.isNight) option.nightColor else option.lightColor
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .semantics { selected = isSelected }
                                    .clickable(
                                        role = Role.RadioButton,
                                        onClickLabel = "${option.label} color tag",
                                    ) {
                                        selectedColorToken = option.token
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 28.dp else 26.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            }
                        }
                    }
                }

                ProfileLabeledInput(
                    label = "Mission (Optional)",
                    value = missionInput,
                    onValueChange = { missionInput = it },
                    placeholder = "Long-term direction or purpose for this domain",
                    singleLine = false,
                    minLines = 2,
                )

                ProfileLabeledInput(
                    label = "Description (Optional)",
                    value = descriptionInput,
                    onValueChange = { descriptionInput = it },
                    placeholder = "Scope and life areas covered by this domain",
                    singleLine = false,
                    minLines = 2,
                )
            }
        }

        if (domain != null && (onScheduleTimeBlockForDomain != null || onAddTaskForDomain != null)) {
            ProfileRoundedCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "ACTIONS FOR THIS MISSION",
                        style = typography.overline,
                        color = profileAccentTextColor(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onScheduleTimeBlockForDomain != null) {
                            SoftPrimaryButton(
                                text = "+ Schedule TimeBlock",
                                onClick = { onScheduleTimeBlockForDomain(domain) },
                                size = SoftButtonSize.COMPACT,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (onAddTaskForDomain != null) {
                            SoftSecondaryButton(
                                text = "+ Add Task",
                                onClick = { onAddTaskForDomain(domain) },
                                size = SoftButtonSize.COMPACT,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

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
                    text = "Archive Safety",
                    style = typography.body.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Goals and entries linked to this domain remain intact if archived.",
                    style = typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }

    if (showArchiveConfirm && domain != null) {
        SoftConfirmationDialog(
            title = "Archive Life Domain?",
            message = "Hidden from active lists. Linked goals and logs remain preserved.",
            confirmLabel = "Archive Record",
            confirmContainerColor = colors.categoryNotes,
            onConfirm = {
                showArchiveConfirm = false
                onArchive(domain.id)
            },
            onDismiss = { showArchiveConfirm = false },
        )
    }
}

@Composable
internal fun LifeVisionDialog(
    initialVision: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    var statement by remember(initialVision) { mutableStateOf(initialVision) }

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
                Text("Life Vision", style = typography.h4, color = colors.textPrimary)
                SoftOutlinedTextField(
                    value = statement,
                    onValueChange = { statement = it },
                    label = "Vision Statement (Optional)",
                    singleLine = false,
                    minLines = 3,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(text = "Save", onClick = { onSave(statement.trim()) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun PersonalValueDialog(
    initialValue: PersonalValue? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String?) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    var title by remember(initialValue?.id) { mutableStateOf(initialValue?.title.orEmpty()) }
    var description by remember(initialValue?.id) { mutableStateOf(initialValue?.description.orEmpty()) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initialValue == null) "Add Value or Principle" else "Edit Value",
                        style = typography.h4,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (initialValue != null && onArchive != null) {
                        SoftToneButton(
                            text = "Archive",
                            containerColor = colors.categoryNotes,
                            onClick = { showArchiveConfirm = true },
                            size = SoftButtonSize.COMPACT,
                        )
                    }
                }
                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Value Title",
                )
                SoftOutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Meaning / Note (Optional)",
                    singleLine = false,
                    minLines = 2,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = title.isNotBlank(),
                        onClick = { onSave(title.trim(), description.trim().ifBlank { null }) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showArchiveConfirm && onArchive != null) {
        SoftConfirmationDialog(
            title = "Archive Value?",
            message = "This guiding value will be hidden from active lists.",
            confirmLabel = "Archive Value",
            confirmContainerColor = colors.categoryNotes,
            onConfirm = {
                showArchiveConfirm = false
                onArchive()
            },
            onDismiss = { showArchiveConfirm = false },
        )
    }
}
