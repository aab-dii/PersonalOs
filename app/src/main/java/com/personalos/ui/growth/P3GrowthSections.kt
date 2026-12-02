package com.personalos.ui.growth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.personalos.core.common.DateTimeUtils
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.ui.components.EmptySectionCard
import com.personalos.ui.components.GradientModalSurface
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftAccentButton
import com.personalos.ui.components.SoftButtonSize
import com.personalos.ui.components.SoftConfirmationDialog
import com.personalos.ui.components.SoftIconButton
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftOutlinedTextField
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.SoftToneButton
import com.personalos.ui.components.StatusBadge
import com.personalos.ui.components.UiDateTimeFormatter

fun LazyListScope.goalsSectionItems(
    goals: List<GoalWithMilestones>,
    domainsById: Map<String, LifeDomain>,
    hasActiveFilterOrSearch: Boolean = false,
    onClearSearchAndFilters: () -> Unit = {},
    onNewGoal: () -> Unit,
    onOpenGoalDetail: (GoalWithMilestones) -> Unit = {},
    onAddMilestone: (GoalWithMilestones) -> Unit,
    onToggleMilestone: (String) -> Unit,
    onUpdateGoalStatus: (String, GoalStatus) -> Unit,
    onArchiveGoal: (String) -> Unit,
) {
    item {
        val spacing = PersonalOSTheme.spacing
        SoftPrimaryButton(
            text = "+ New Goal",
            onClick = onNewGoal,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageHorizontalPadding),
        )
    }
    if (goals.isEmpty()) {
        item {
            val spacing = PersonalOSTheme.spacing
            Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                if (hasActiveFilterOrSearch) {
                    EmptySectionCard(
                        title = "No matching items found",
                        message = "No goals match your current search.",
                        isSearchEmpty = true,
                        actionLabel = "Clear Search & Filters",
                        onAction = onClearSearchAndFilters,
                    )
                } else {
                    EmptySectionCard(
                        title = "No active goals",
                        message = "Set meaningful outcomes with optional milestones and optional Life Domain links.",
                    )
                }
            }
        }
    } else {
        items(goals, key = { it.goal.id }) { item ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = item.goal.lifeDomainId?.let { domainsById[it]?.name }

            SoftMinimalCard(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                onClick = { onOpenGoalDetail(item) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        domainName?.let {
                            StatusBadge(text = it, backgroundColor = colors.categoryLearning)
                        }
                        item.goal.targetDate?.let {
                            Text(
                                "Target ${UiDateTimeFormatter.formatFriendlyDate(it)}",
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    StatusBadge(
                        text = item.goal.status.name.lowercase().replaceFirstChar { it.uppercase() },
                        backgroundColor = when (item.goal.status) {
                            GoalStatus.COMPLETED -> colors.categoryWellbeing
                            GoalStatus.PAUSED -> colors.categoryPersonal
                            GoalStatus.ACTIVE -> colors.elevatedSurface
                            GoalStatus.ARCHIVED -> colors.categoryNotes
                        },
                    )
                }
                Text(item.goal.title, style = typography.h4, color = colors.textPrimary)
                item.goal.description?.let { desc ->
                    Text(desc, style = typography.body, color = colors.textSecondary)
                }
                if (item.milestones.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = colors.primary,
                        trackColor = colors.elevatedSurface,
                    )
                    Text(
                        text = "Milestones: ${item.completedCount}/${item.totalCount}",
                        style = typography.caption,
                        color = colors.textSecondary,
                    )
                    item.milestones.forEach { milestone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleMilestone(milestone.id) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${if (milestone.isCompleted) "[x]" else "[ ]"} ${milestone.title}",
                                style = typography.body,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onToggleMilestone(milestone.id) }) {
                                Text(if (milestone.isCompleted) "Undo" else "Done", color = colors.primary)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(
                        text = "+ Milestone",
                        onClick = { onAddMilestone(item) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                    val nextStatus = if (item.goal.status == GoalStatus.COMPLETED) {
                        GoalStatus.ACTIVE
                    } else {
                        GoalStatus.COMPLETED
                    }
                    SoftSecondaryButton(
                        text = if (nextStatus == GoalStatus.COMPLETED) "Complete" else "Reopen",
                        onClick = { onUpdateGoalStatus(item.goal.id, nextStatus) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                    SoftSecondaryButton(
                        text = "Archive",
                        onClick = { onArchiveGoal(item.goal.id) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                }
            }
        }
    }
}

fun LazyListScope.journalSectionItems(
    entries: List<JournalEntry>,
    domainsById: Map<String, LifeDomain>,
    hasActiveFilterOrSearch: Boolean = false,
    onClearSearchAndFilters: () -> Unit = {},
    onNewEntry: () -> Unit,
    onOpenEntryDetail: (JournalEntry) -> Unit = {},
    onArchiveEntry: (String) -> Unit,
) {
    item {
        val spacing = PersonalOSTheme.spacing
        SoftPrimaryButton(
            text = "+ New Entry",
            onClick = onNewEntry,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageHorizontalPadding),
        )
    }
    if (entries.isEmpty()) {
        item {
            val spacing = PersonalOSTheme.spacing
            Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                if (hasActiveFilterOrSearch) {
                    EmptySectionCard(
                        title = "No matching items found",
                        message = "No journal entries match your current search.",
                        isSearchEmpty = true,
                        actionLabel = "Clear Search & Filters",
                        onAction = onClearSearchAndFilters,
                    )
                } else {
                    EmptySectionCard(
                        title = "Journal is clear",
                        message = "Write freely about thoughts, observations, or calm progress notes.",
                    )
                }
            }
        }
    } else {
        items(entries, key = { it.id }) { entry ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = entry.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                onClick = { onOpenEntryDetail(entry) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title ?: "Journal · ${UiDateTimeFormatter.formatFriendlyDate(entry.date)}",
                            style = typography.h4,
                            color = colors.textPrimary,
                        )
                        val meta = listOfNotNull(
                            UiDateTimeFormatter.formatFriendlyDate(entry.date),
                            domainName,
                        ).joinToString(" · ")
                        Text(meta, style = typography.caption, color = colors.textSecondary)
                    }
                    entry.moodTag?.let { mood ->
                        StatusBadge(text = "Mood: $mood", backgroundColor = colors.categoryWellbeing)
                    }
                }
                Text(entry.content, style = typography.body, color = colors.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { onArchiveEntry(entry.id) }) {
                        Text("Archive", color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

fun LazyListScope.reflectionSectionItems(
    reflections: List<ReflectionEntry>,
    domainsById: Map<String, LifeDomain>,
    hasActiveFilterOrSearch: Boolean = false,
    onClearSearchAndFilters: () -> Unit = {},
    onNewReflection: () -> Unit,
    onArchiveReflection: (String) -> Unit,
) {
    item {
        val spacing = PersonalOSTheme.spacing
        SoftPrimaryButton(
            text = "+ New Reflection",
            onClick = onNewReflection,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageHorizontalPadding),
        )
    }
    if (reflections.isEmpty()) {
        item {
            val spacing = PersonalOSTheme.spacing
            Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                if (hasActiveFilterOrSearch) {
                    EmptySectionCard(
                        title = "No matching items found",
                        message = "No reflections match your current search.",
                        isSearchEmpty = true,
                        actionLabel = "Clear Search & Filters",
                        onAction = onClearSearchAndFilters,
                    )
                } else {
                    EmptySectionCard(
                        title = "No reflections saved",
                        message = "Use Daily, Weekly, Goal, or Life Domain review prompts at your own pace.",
                    )
                }
            }
        }
    } else {
        items(reflections, key = { it.id }) { entry ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = entry.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = typography.h4, color = colors.textPrimary)
                        val meta = listOfNotNull(
                            UiDateTimeFormatter.formatFriendlyDate(entry.date),
                            domainName,
                        ).joinToString(" · ")
                        Text(meta, style = typography.caption, color = colors.textSecondary)
                    }
                    StatusBadge(
                        text = entry.templateType.displayName,
                        backgroundColor = colors.categoryLearning,
                    )
                }
                Text(entry.promptsSummary, style = typography.caption, color = colors.textSecondary)
                Text(entry.responseContent, style = typography.body, color = colors.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onArchiveReflection(entry.id) }) {
                        Text("Archive", color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

fun LazyListScope.learningSectionItems(
    items: List<LearningItem>,
    domainsById: Map<String, LifeDomain>,
    hasActiveFilterOrSearch: Boolean = false,
    onClearSearchAndFilters: () -> Unit = {},
    onNewLearning: () -> Unit,
    onUpdateItem: (LearningItem) -> Unit,
    onArchiveItem: (String) -> Unit,
) {
    item {
        val spacing = PersonalOSTheme.spacing
        SoftPrimaryButton(
            text = "+ New Learning",
            onClick = onNewLearning,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageHorizontalPadding),
        )
    }
    if (items.isEmpty()) {
        item {
            val spacing = PersonalOSTheme.spacing
            Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                if (hasActiveFilterOrSearch) {
                    EmptySectionCard(
                        title = "No matching items found",
                        message = "No learning topics match your current search.",
                        isSearchEmpty = true,
                        actionLabel = "Clear Search & Filters",
                        onAction = onClearSearchAndFilters,
                    )
                } else {
                    EmptySectionCard(
                        title = "No learning topics yet",
                        message = "Keep a lightweight list of topics, resources, and personal notes.",
                    )
                }
            }
        }
    } else {
        items(items, key = { it.id }) { learning ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = learning.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                onClick = { onUpdateItem(learning) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(learning.topic, style = typography.h4, color = colors.textPrimary)
                        val meta = listOfNotNull(
                            "${learning.progressPercent}%",
                            domainName,
                            learning.resourceReference,
                        ).joinToString(" · ")
                        Text(meta, style = typography.caption, color = colors.textSecondary)
                    }
                    StatusBadge(
                        text = when (learning.status) {
                            LearningStatus.TO_LEARN -> "To Learn"
                            LearningStatus.IN_PROGRESS -> "In Progress"
                            LearningStatus.COMPLETED -> "Completed"
                            LearningStatus.ARCHIVED -> "Archived"
                        },
                        backgroundColor = when (learning.status) {
                            LearningStatus.COMPLETED -> colors.categoryWellbeing
                            LearningStatus.IN_PROGRESS -> colors.elevatedSurface
                            LearningStatus.TO_LEARN -> colors.categoryPersonal
                            LearningStatus.ARCHIVED -> colors.categoryNotes
                        },
                    )
                }
                LinearProgressIndicator(
                    progress = { learning.progressPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = colors.primary,
                    trackColor = colors.elevatedSurface,
                )
                learning.notes?.let { notes ->
                    Text(notes, style = typography.body, color = colors.textSecondary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftAccentButton(
                        text = "Update Progress",
                        onClick = { onUpdateItem(learning) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                    SoftSecondaryButton(
                        text = "Archive",
                        onClick = { onArchiveItem(learning.id) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                }
            }
        }
    }
}

fun LazyListScope.skillsSectionItems(
    skills: List<SkillCompetency>,
    domainsById: Map<String, LifeDomain>,
    hasActiveFilterOrSearch: Boolean = false,
    onClearSearchAndFilters: () -> Unit = {},
    onNewSkill: () -> Unit,
    onEditLevel: (SkillCompetency) -> Unit,
    onArchiveSkill: (String) -> Unit,
) {
    item {
        val spacing = PersonalOSTheme.spacing
        SoftPrimaryButton(
            text = "+ New Skill",
            onClick = onNewSkill,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.pageHorizontalPadding),
        )
    }
    if (skills.isEmpty()) {
        item {
            val spacing = PersonalOSTheme.spacing
            Box(modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding)) {
                if (hasActiveFilterOrSearch) {
                    EmptySectionCard(
                        title = "No matching items found",
                        message = "No skills match your current search.",
                        isSearchEmpty = true,
                        actionLabel = "Clear Search & Filters",
                        onAction = onClearSearchAndFilters,
                    )
                } else {
                    EmptySectionCard(
                        title = "No skills tracked yet",
                        message = "Track skills you are building along with self-assessed comfort levels.",
                    )
                }
            }
        }
    } else {
        items(skills, key = { it.id }) { skill ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = skill.lifeDomainId?.let { domainsById[it]?.name }
            val levelColor = when (skill.level) {
                SkillProficiencyLevel.PROFICIENT -> colors.categoryWellbeing
                SkillProficiencyLevel.ADVANCED -> colors.categoryLearning
                SkillProficiencyLevel.COMPETENT -> colors.categoryPersonal
                SkillProficiencyLevel.DEVELOPING, SkillProficiencyLevel.BEGINNER -> colors.elevatedSurface
            }
            SoftMinimalCard(
                modifier = Modifier.padding(horizontal = spacing.pageHorizontalPadding),
                onClick = { onEditLevel(skill) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(skill.name, style = typography.h4, color = colors.textPrimary)
                        domainName?.let {
                            Text(it, style = typography.caption, color = colors.textSecondary)
                        }
                    }
                    StatusBadge(
                        text = skill.level.label,
                        backgroundColor = levelColor,
                    )
                }
                skill.practiceNotes?.let { notes ->
                    Text(notes, style = typography.body, color = colors.textSecondary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(
                        text = "Update Level",
                        onClick = { onEditLevel(skill) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                    SoftSecondaryButton(
                        text = "Archive",
                        onClick = { onArchiveSkill(skill.id) },
                        modifier = Modifier.weight(1f),
                        size = SoftButtonSize.COMPACT,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionalLifeDomainSelector(
    domains: List<LifeDomain>,
    selectedDomainId: String?,
    onSelect: (String?) -> Unit,
    selectedPillColor: Color = PersonalOSTheme.colors.categoryLearning,
) {
    if (domains.isEmpty()) return
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Life Domain (Optional)",
            style = typography.caption,
            color = colors.textSecondary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val noneSelected = selectedDomainId == null
            Surface(
                modifier = Modifier.clickable { onSelect(null) },
                shape = CircleShape,
                color = if (noneSelected) colors.primaryButtonContainer else colors.surface,
                border = BorderStroke(1.dp, if (noneSelected) colors.primaryButtonContainer else colors.border),
            ) {
                Text(
                    text = "None",
                    style = typography.caption.copy(fontWeight = FontWeight.Medium),
                    color = if (noneSelected) colors.primaryButtonContent else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            domains.forEach { domain ->
                val isSelected = selectedDomainId == domain.id
                Surface(
                    modifier = Modifier.clickable { onSelect(domain.id) },
                    shape = CircleShape,
                    color = if (isSelected) selectedPillColor else colors.surface,
                    border = BorderStroke(1.dp, if (isSelected) selectedPillColor else colors.border),
                ) {
                    Text(
                        text = domain.name,
                        style = typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (isSelected) colors.onCategoryChip else colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun GoalDetailDialog(
    item: GoalWithMilestones,
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onEditGoal: (Goal) -> Unit,
    onUpdateStatus: (GoalStatus) -> Unit,
    onAddMilestone: () -> Unit,
    onToggleMilestone: (String) -> Unit,
    onArchiveGoal: () -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    val goal = item.goal
    val domainName = goal.lifeDomainId?.let { id -> domains.find { it.id == id }?.name }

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
                    Text("Goal Detail", style = typography.h3, color = colors.textPrimary)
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
                        domainName?.let {
                            StatusBadge(text = it, backgroundColor = colors.categoryLearning)
                        }
                        goal.targetDate?.let {
                            Text(
                                "Target ${UiDateTimeFormatter.formatFriendlyDate(it)}",
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Text(goal.title, style = typography.h3, color = colors.textPrimary)
                    goal.description?.let {
                        Text(it, style = typography.body, color = colors.textSecondary)
                    }
                    if (item.milestones.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = colors.primary,
                            trackColor = colors.elevatedSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                    ) {
                        listOf(
                            GoalStatus.ACTIVE to "Active",
                            GoalStatus.PAUSED to "Paused",
                            GoalStatus.COMPLETED to "Completed",
                        ).forEach { (statusOption, label) ->
                            val selected = goal.status == statusOption
                            val bg = when {
                                !selected -> colors.elevatedSurface
                                statusOption == GoalStatus.COMPLETED -> colors.categoryWellbeing
                                statusOption == GoalStatus.PAUSED -> colors.categoryPersonal
                                else -> colors.accentButtonContainer
                            }
                            val fg = when {
                                !selected -> colors.textSecondary
                                statusOption == GoalStatus.ACTIVE -> colors.accentButtonContent
                                else -> colors.onCategoryChip
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(bg)
                                    .clickable { onUpdateStatus(statusOption) }
                                    .padding(vertical = spacing.space8),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = fg,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Milestones (${item.completedCount}/${item.totalCount})",
                    style = typography.label,
                    color = colors.textPrimary,
                )
                if (item.milestones.isEmpty()) {
                    SoftMinimalCard(containerColor = colors.elevatedSurface) {
                        Text(
                            text = "No milestones added yet. Break this goal into calm intermediate steps if helpful.",
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    item.milestones.forEach { milestone ->
                        SoftMinimalCard(onClick = { onToggleMilestone(milestone.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${if (milestone.isCompleted) "[x]" else "[ ]"} ${milestone.title}",
                                    style = typography.body,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                StatusBadge(
                                    text = if (milestone.isCompleted) "Done" else "Open",
                                    backgroundColor = if (milestone.isCompleted) {
                                        colors.categoryWellbeing
                                    } else {
                                        colors.elevatedSurface
                                    },
                                )
                            }
                        }
                    }
                }

                SoftPrimaryButton(
                    text = "+ Add Milestone",
                    onClick = onAddMilestone,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showEditForm) {
        GoalCreateDialog(
            initialGoal = goal,
            domains = domains,
            onDismiss = { showEditForm = false },
            onConfirm = { newTitle, newDesc, newTarget, newDomainId ->
                onEditGoal(
                    goal.copy(
                        title = newTitle,
                        description = newDesc,
                        targetDate = newTarget,
                        lifeDomainId = newDomainId,
                    ),
                )
                showEditForm = false
            },
        )
    }

    if (showArchiveConfirm) {
        SoftConfirmationDialog(
            title = "Archive Goal?",
            message = "Hidden from active goals. Linked reflections, learning notes, and logs stay preserved.",
            confirmLabel = "Archive Goal",
            confirmContainerColor = colors.categoryPersonal,
            onConfirm = {
                showArchiveConfirm = false
                onArchiveGoal()
            },
            onDismiss = { showArchiveConfirm = false },
        )
    }
}

@Composable
fun GoalCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String?, targetDate: String?, lifeDomainId: String?) -> Unit,
    initialGoal: Goal? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var title by remember(initialGoal) { mutableStateOf(initialGoal?.title.orEmpty()) }
    var description by remember(initialGoal) { mutableStateOf(initialGoal?.description.orEmpty()) }
    var targetDate by remember(initialGoal) { mutableStateOf(initialGoal?.targetDate.orEmpty()) }
    var selectedDomainId by remember(initialGoal) { mutableStateOf(initialGoal?.lifeDomainId) }
    var dateError by remember { mutableStateOf<String?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text(
                        text = if (initialGoal == null) "Add Goal" else "Edit Goal",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    Box(modifier = Modifier.size(40.dp))
                }
                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Goal Title",
                )
                SoftOutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (Optional)",
                    singleLine = false,
                    minLines = 2,
                )
                SoftOutlinedTextField(
                    value = targetDate,
                    onValueChange = {
                        targetDate = it
                        dateError = null
                    },
                    label = "Target Date YYYY-MM-DD (Optional)",
                    errorText = dateError,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = title.isNotBlank(),
                        onClick = {
                            val normalized = targetDate.trim().ifBlank { null }
                            val valid = normalized == null || runCatching { DateTimeUtils.parseIsoDate(normalized) }.isSuccess
                            if (!valid) {
                                dateError = "Use ISO format YYYY-MM-DD"
                            } else {
                                onConfirm(
                                    title.trim(),
                                    description.trim().ifBlank { null },
                                    normalized,
                                    selectedDomainId,
                                )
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
fun MilestoneCreateDialog(
    goalTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing
    var title by remember { mutableStateOf("") }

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
                Text("Milestone for $goalTitle", style = typography.h4, color = colors.textPrimary)
                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Milestone Title",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Add",
                        enabled = title.isNotBlank(),
                        onClick = { onConfirm(title.trim()) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (title: String?, content: String, moodTag: String?, lifeDomainId: String?) -> Unit,
    initialEntry: JournalEntry? = null,
    selectedDate: String = "",
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var title by remember(initialEntry) { mutableStateOf(initialEntry?.title.orEmpty()) }
    var content by remember(initialEntry) { mutableStateOf(initialEntry?.content.orEmpty()) }
    var mood by remember(initialEntry) { mutableStateOf(initialEntry?.moodTag.orEmpty()) }
    var selectedDomainId by remember(initialEntry) { mutableStateOf(initialEntry?.lifeDomainId) }
    val presetMoods = listOf("Calm", "Focused", "Grateful")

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text(
                        text = if (initialEntry == null) "Journal Editor" else "Edit Journal Entry",
                        style = typography.h3,
                        color = colors.textPrimary,
                    )
                    if (mood.isNotBlank()) {
                        StatusBadge(text = "Mood: $mood", backgroundColor = colors.categoryWellbeing)
                    } else {
                        Box(modifier = Modifier.size(40.dp))
                    }
                }
                if (selectedDate.isNotBlank()) {
                    Text(selectedDate, style = typography.caption, color = colors.textSecondary)
                }
                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title (Optional)",
                )
                SoftOutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Thoughts / Notes",
                    singleLine = false,
                    minLines = 5,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presetMoods.forEach { preset ->
                        val active = mood.equals(preset, ignoreCase = true)
                        Surface(
                            modifier = Modifier.clickable { mood = if (active) "" else preset },
                            shape = CircleShape,
                            color = if (active) colors.categoryWellbeing else colors.surface,
                            border = BorderStroke(1.dp, if (active) colors.categoryWellbeing else colors.border),
                        ) {
                            Text(
                                text = preset,
                                style = typography.caption.copy(fontWeight = FontWeight.Medium),
                                color = if (active) colors.onCategoryChip else colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                SoftOutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    label = "Mood / State (Optional)",
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                    selectedPillColor = colors.categoryWellbeing,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = content.isNotBlank(),
                        onClick = {
                            onConfirm(
                                title.trim().ifBlank { null },
                                content.trim(),
                                mood.trim().ifBlank { null },
                                selectedDomainId,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun ReflectionCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (
        type: ReflectionTemplateType,
        title: String,
        response: String,
        lifeDomainId: String?,
    ) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var templateType by remember { mutableStateOf(ReflectionTemplateType.WEEKLY_REVIEW) }
    var title by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text("Structured Reflection", style = typography.h3, color = colors.textPrimary)
                    Box(modifier = Modifier.size(40.dp))
                }
                SegmentedPillRow(
                    options = listOf(
                        ReflectionTemplateType.DAILY_REFLECTION to "Daily",
                        ReflectionTemplateType.WEEKLY_REVIEW to "Weekly",
                        ReflectionTemplateType.GOAL_REVIEW to "Goal",
                        ReflectionTemplateType.LIFE_DOMAIN_REVIEW to "Domain",
                    ),
                    selected = templateType,
                    onSelect = { templateType = it },
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = PersonalOSTheme.shapes.standardCard,
                    color = colors.elevatedSurface,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.cardInternalPadding),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("GUIDING PROMPT", style = typography.overline, color = colors.primary)
                        Text(templateType.defaultPrompt, style = typography.body, color = colors.textPrimary)
                    }
                }
                SoftOutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Reflection Title (Optional)",
                )
                SoftOutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = "Your Reflection",
                    singleLine = false,
                    minLines = 4,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                    selectedPillColor = colors.categoryWellbeing,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = response.isNotBlank(),
                        onClick = {
                            onConfirm(templateType, title.trim(), response.trim(), selectedDomainId)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun LearningCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (topic: String, resource: String?, notes: String?, lifeDomainId: String?) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var topic by remember { mutableStateOf("") }
    var resource by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text("New Learning Topic", style = typography.h3, color = colors.textPrimary)
                    Box(modifier = Modifier.size(40.dp))
                }
                SoftOutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = "Topic / Concept",
                )
                SoftOutlinedTextField(
                    value = resource,
                    onValueChange = { resource = it },
                    label = "Resource / Reference (Optional)",
                )
                SoftOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (Optional)",
                    singleLine = false,
                    minLines = 3,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = topic.isNotBlank(),
                        onClick = {
                            onConfirm(
                                topic.trim(),
                                resource.trim().ifBlank { null },
                                notes.trim().ifBlank { null },
                                selectedDomainId,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun LearningUpdateDialog(
    item: LearningItem,
    domains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (LearningItem) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var topic by remember(item) { mutableStateOf(item.topic) }
    var resource by remember(item) { mutableStateOf(item.resourceReference.orEmpty()) }
    var status by remember(item) { mutableStateOf(item.status) }
    var progressText by remember(item) { mutableStateOf(item.progressPercent.toString()) }
    var notes by remember(item) { mutableStateOf(item.notes.orEmpty()) }
    var selectedDomainId by remember(item) { mutableStateOf(item.lifeDomainId) }

    val pct = progressText.toIntOrNull()?.coerceIn(0, 100)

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "←", onClick = onDismiss)
                    Text("Learning Detail & Edit", style = typography.h3, color = colors.textPrimary)
                    if (onArchive != null) {
                        SoftToneButton(
                            text = "Archive",
                            containerColor = colors.categoryNotes,
                            onClick = onArchive,
                            size = SoftButtonSize.COMPACT,
                        )
                    } else {
                        Box(modifier = Modifier.size(40.dp))
                    }
                }
                SoftOutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = "Topic / Concept",
                )
                SoftOutlinedTextField(
                    value = resource,
                    onValueChange = { resource = it },
                    label = "Resource Reference (Optional)",
                )
                Text(
                    text = "Status & Progress (${pct ?: item.progressPercent}%)",
                    style = typography.label,
                    color = colors.textPrimary,
                )
                SegmentedPillRow(
                    options = listOf(
                        LearningStatus.TO_LEARN to "To Learn",
                        LearningStatus.IN_PROGRESS to "In Progress",
                        LearningStatus.COMPLETED to "Completed",
                    ),
                    selected = status,
                    onSelect = {
                        status = it
                        if (it == LearningStatus.COMPLETED) {
                            progressText = "100"
                        }
                    },
                )
                LinearProgressIndicator(
                    progress = { (pct ?: 0) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = colors.primary,
                    trackColor = colors.elevatedSurface,
                )
                SoftOutlinedTextField(
                    value = progressText,
                    onValueChange = { progressText = it },
                    label = "Progress (0-100)",
                    errorText = if (pct == null) "Enter an integer from 0 to 100" else null,
                )
                SoftOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Practice / Takeaways (Optional)",
                    singleLine = false,
                    minLines = 3,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                SoftPrimaryButton(
                    text = "Save",
                    enabled = topic.isNotBlank() && pct != null,
                    onClick = {
                        onConfirm(
                            item.copy(
                                topic = topic.trim(),
                                resourceReference = resource.trim().ifBlank { null },
                                status = status,
                                progressPercent = pct ?: 0,
                                notes = notes.trim().ifBlank { null },
                                lifeDomainId = selectedDomainId,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun SkillCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        level: SkillProficiencyLevel,
        practiceNotes: String?,
        lifeDomainId: String?,
    ) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var name by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(SkillProficiencyLevel.BEGINNER) }
    var notes by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "×", onClick = onDismiss)
                    Text("Add Skill / Competency", style = typography.h3, color = colors.textPrimary)
                    Box(modifier = Modifier.size(40.dp))
                }
                SoftOutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Skill / Competency Name",
                )
                SkillProficiencyChips(selected = level, onSelect = { level = it })
                SoftOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Practice Notes (Optional)",
                    singleLine = false,
                    minLines = 3,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space8),
                ) {
                    SoftSecondaryButton(text = "Cancel", onClick = onDismiss, modifier = Modifier.weight(1f))
                    SoftPrimaryButton(
                        text = "Save",
                        enabled = name.isNotBlank(),
                        onClick = {
                            onConfirm(
                                name.trim(),
                                level,
                                notes.trim().ifBlank { null },
                                selectedDomainId,
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun SkillLevelDialog(
    skill: SkillCompetency,
    domains: List<LifeDomain> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (SkillCompetency) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    val spacing = PersonalOSTheme.spacing

    var name by remember(skill) { mutableStateOf(skill.name) }
    var level by remember(skill) { mutableStateOf(skill.level) }
    var notes by remember(skill) { mutableStateOf(skill.practiceNotes.orEmpty()) }
    var selectedDomainId by remember(skill) { mutableStateOf(skill.lifeDomainId) }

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
                verticalArrangement = Arrangement.spacedBy(spacing.space12),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SoftIconButton(symbol = "←", onClick = onDismiss)
                    Text("Skill Detail & Edit", style = typography.h3, color = colors.textPrimary)
                    if (onArchive != null) {
                        SoftToneButton(
                            text = "Archive",
                            containerColor = colors.categoryNotes,
                            onClick = onArchive,
                            size = SoftButtonSize.COMPACT,
                        )
                    } else {
                        Box(modifier = Modifier.size(40.dp))
                    }
                }
                SoftOutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Skill / Competency Name",
                )
                SkillProficiencyChips(selected = level, onSelect = { level = it })
                SoftOutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Practice Notes (Optional)",
                    singleLine = false,
                    minLines = 3,
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
                SoftPrimaryButton(
                    text = "Save",
                    enabled = name.isNotBlank(),
                    onClick = {
                        onConfirm(
                            skill.copy(
                                name = name.trim(),
                                level = level,
                                practiceNotes = notes.trim().ifBlank { null },
                                lifeDomainId = selectedDomainId,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillProficiencyChips(
    selected: SkillProficiencyLevel,
    onSelect: (SkillProficiencyLevel) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val typography = PersonalOSTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Self-Assessed Level", style = typography.caption, color = colors.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SkillProficiencyLevel.entries.forEach { levelOption ->
                val active = levelOption == selected
                Surface(
                    modifier = Modifier.clickable { onSelect(levelOption) },
                    shape = CircleShape,
                    color = if (active) colors.categoryWellbeing else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.categoryWellbeing else colors.border),
                ) {
                    Text(
                        text = if (active) "✓ ${levelOption.label}" else levelOption.label,
                        style = typography.caption.copy(fontWeight = FontWeight.Medium),
                        color = if (active) colors.onCategoryChip else colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
