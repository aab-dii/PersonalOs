package com.personalos.ui.growth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import com.personalos.core.design.theme.PersonalOSTheme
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
import com.personalos.ui.components.SegmentedPillRow
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton
import com.personalos.ui.components.StatusBadge

fun LazyListScope.goalsSectionItems(
    goals: List<GoalWithMilestones>,
    domainsById: Map<String, LifeDomain>,
    onNewGoal: () -> Unit,
    onAddMilestone: (GoalWithMilestones) -> Unit,
    onToggleMilestone: (String) -> Unit,
    onUpdateGoalStatus: (String, GoalStatus) -> Unit,
    onArchiveGoal: (String) -> Unit,
) {
    item {
        SoftPrimaryButton(
            text = "+ New Goal",
            onClick = onNewGoal,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (goals.isEmpty()) {
        item {
            EmptySectionCard(
                title = "No active goals",
                message = "Set meaningful outcomes with optional milestones and optional Life Domain links.",
            )
        }
    } else {
        items(goals, key = { it.goal.id }) { item ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = item.goal.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.goal.title, style = typography.h4, color = colors.textPrimary)
                        val meta = listOfNotNull(
                            domainName,
                            item.goal.targetDate?.let { "Target $it" },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = typography.caption, color = colors.textSecondary)
                        }
                    }
                    StatusBadge(
                        text = item.goal.status.name,
                        backgroundColor = if (item.goal.status == GoalStatus.COMPLETED) {
                            colors.categoryWellbeing
                        } else {
                            colors.elevatedSurface
                        },
                    )
                }
                item.goal.description?.let { desc ->
                    Text(desc, style = typography.body, color = colors.textSecondary)
                }
                if (item.milestones.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { item.progressFraction },
                        modifier = Modifier.fillMaxWidth(),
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
                            TextButton(onClick = { onToggleMilestone(milestone.id) }) {
                                Text(if (milestone.isCompleted) "Undo" else "Done")
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    SoftSecondaryButton(
                        text = "+ Milestone",
                        onClick = { onAddMilestone(item) },
                    )
                    val nextStatus = if (item.goal.status == GoalStatus.COMPLETED) {
                        GoalStatus.ACTIVE
                    } else {
                        GoalStatus.COMPLETED
                    }
                    SoftSecondaryButton(
                        text = if (nextStatus == GoalStatus.COMPLETED) "Complete" else "Reopen",
                        onClick = { onUpdateGoalStatus(item.goal.id, nextStatus) },
                    )
                    TextButton(onClick = { onArchiveGoal(item.goal.id) }) {
                        Text("Archive")
                    }
                }
            }
        }
    }
}

fun LazyListScope.journalSectionItems(
    entries: List<JournalEntry>,
    domainsById: Map<String, LifeDomain>,
    onNewEntry: () -> Unit,
    onArchiveEntry: (String) -> Unit,
) {
    item {
        SoftPrimaryButton(
            text = "+ New Entry",
            onClick = onNewEntry,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (entries.isEmpty()) {
        item {
            EmptySectionCard(
                title = "Journal is clear",
                message = "Write freely about thoughts, observations, or calm progress notes.",
            )
        }
    } else {
        items(entries, key = { it.id }) { entry ->
            val colors = PersonalOSTheme.colors
            val typography = PersonalOSTheme.typography
            val domainName = entry.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title ?: "Journal · ${entry.date}",
                            style = typography.h4,
                            color = colors.textPrimary,
                        )
                        val meta = listOfNotNull(entry.date, domainName, entry.moodTag).joinToString(" · ")
                        Text(meta, style = typography.caption, color = colors.textSecondary)
                    }
                    TextButton(onClick = { onArchiveEntry(entry.id) }) {
                        Text("Archive")
                    }
                }
                Text(entry.content, style = typography.body, color = colors.textPrimary)
            }
        }
    }
}

fun LazyListScope.reflectionSectionItems(
    reflections: List<ReflectionEntry>,
    domainsById: Map<String, LifeDomain>,
    onNewReflection: () -> Unit,
    onArchiveReflection: (String) -> Unit,
) {
    item {
        SoftPrimaryButton(
            text = "+ New Reflection",
            onClick = onNewReflection,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (reflections.isEmpty()) {
        item {
            EmptySectionCard(
                title = "No reflections saved",
                message = "Use Daily, Weekly, Goal, or Life Domain review prompts at your own pace.",
            )
        }
    } else {
        items(reflections, key = { it.id }) { entry ->
            val colors = PersonalOSTheme.colors
            val typography = PersonalOSTheme.typography
            val domainName = entry.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.title, style = typography.h4, color = colors.textPrimary)
                        val meta = listOfNotNull(entry.date, domainName).joinToString(" · ")
                        Text(meta, style = typography.caption, color = colors.textSecondary)
                    }
                    StatusBadge(
                        text = entry.templateType.displayName,
                        backgroundColor = colors.elevatedSurface,
                    )
                }
                Text(entry.promptsSummary, style = typography.caption, color = colors.textSecondary)
                Text(entry.responseContent, style = typography.body, color = colors.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onArchiveReflection(entry.id) }) { Text("Archive") }
                }
            }
        }
    }
}

fun LazyListScope.learningSectionItems(
    items: List<LearningItem>,
    domainsById: Map<String, LifeDomain>,
    onNewLearning: () -> Unit,
    onUpdateItem: (LearningItem) -> Unit,
    onArchiveItem: (String) -> Unit,
) {
    item {
        SoftPrimaryButton(
            text = "+ New Learning",
            onClick = onNewLearning,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (items.isEmpty()) {
        item {
            EmptySectionCard(
                title = "No learning topics yet",
                message = "Keep a lightweight list of topics, resources, and personal notes.",
            )
        }
    } else {
        items(items, key = { it.id }) { learning ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = learning.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard {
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
                        text = learning.status.name,
                        backgroundColor = if (learning.status == LearningStatus.COMPLETED) {
                            colors.categoryWellbeing
                        } else {
                            colors.elevatedSurface
                        },
                    )
                }
                LinearProgressIndicator(
                    progress = { learning.progressPercent / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.elevatedSurface,
                )
                learning.notes?.let { notes ->
                    Text(notes, style = typography.body, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    SoftSecondaryButton(text = "Update Progress", onClick = { onUpdateItem(learning) })
                    TextButton(onClick = { onArchiveItem(learning.id) }) { Text("Archive") }
                }
            }
        }
    }
}

fun LazyListScope.skillsSectionItems(
    skills: List<SkillCompetency>,
    domainsById: Map<String, LifeDomain>,
    onNewSkill: () -> Unit,
    onEditLevel: (SkillCompetency) -> Unit,
    onArchiveSkill: (String) -> Unit,
) {
    item {
        SoftPrimaryButton(
            text = "+ New Skill",
            onClick = onNewSkill,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (skills.isEmpty()) {
        item {
            EmptySectionCard(
                title = "No skills tracked yet",
                message = "Track skills you are building along with self-assessed comfort levels.",
            )
        }
    } else {
        items(skills, key = { it.id }) { skill ->
            val colors = PersonalOSTheme.colors
            val spacing = PersonalOSTheme.spacing
            val typography = PersonalOSTheme.typography
            val domainName = skill.lifeDomainId?.let { domainsById[it]?.name }
            SoftMinimalCard {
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
                        backgroundColor = colors.elevatedSurface,
                    )
                }
                skill.practiceNotes?.let { notes ->
                    Text(notes, style = typography.body, color = colors.textSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space8)) {
                    SoftSecondaryButton(text = "Update Level", onClick = { onEditLevel(skill) })
                    TextButton(onClick = { onArchiveSkill(skill.id) }) { Text("Archive") }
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
) {
    if (domains.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Life Domain (Optional)", style = PersonalOSTheme.typography.caption)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TextButton(onClick = { onSelect(null) }) {
                Text(if (selectedDomainId == null) "[None]" else "None")
            }
            domains.forEach { domain ->
                TextButton(onClick = { onSelect(domain.id) }) {
                    Text(if (selectedDomainId == domain.id) "[${domain.name}]" else domain.name)
                }
            }
        }
    }
}

@Composable
fun GoalCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String?, targetDate: String?, lifeDomainId: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var targetDate by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetDate,
                    onValueChange = { targetDate = it },
                    label = { Text("Target Date YYYY-MM-DD (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        title,
                        description.ifBlank { null },
                        targetDate.ifBlank { null },
                        selectedDomainId,
                    )
                },
                enabled = title.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun MilestoneCreateDialog(
    goalTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Milestone for $goalTitle") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Milestone Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title) }, enabled = title.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun JournalCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (title: String?, content: String, moodTag: String?, lifeDomainId: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Journal Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Thoughts / Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it },
                    label = { Text("Mood / State (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        title.ifBlank { null },
                        content,
                        mood.ifBlank { null },
                        selectedDomainId,
                    )
                },
                enabled = content.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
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
    var templateType by remember { mutableStateOf(ReflectionTemplateType.DAILY_REFLECTION) }
    var title by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Structured Reflection") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedPillRow(
                    options = listOf(
                        ReflectionTemplateType.DAILY_REFLECTION to "Daily",
                        ReflectionTemplateType.WEEKLY_REVIEW to "Weekly",
                    ),
                    selected = templateType,
                    onSelect = { templateType = it },
                )
                SegmentedPillRow(
                    options = listOf(
                        ReflectionTemplateType.GOAL_REVIEW to "Goal",
                        ReflectionTemplateType.LIFE_DOMAIN_REVIEW to "Domain",
                    ),
                    selected = templateType,
                    onSelect = { templateType = it },
                )
                Text(
                    text = "Prompt: ${templateType.defaultPrompt}",
                    style = PersonalOSTheme.typography.caption,
                    color = PersonalOSTheme.colors.textSecondary,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = { Text("Your Reflection") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(templateType, title, response, selectedDomainId) },
                enabled = response.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun LearningCreateDialog(
    domains: List<LifeDomain>,
    onDismiss: () -> Unit,
    onConfirm: (topic: String, resource: String?, notes: String?, lifeDomainId: String?) -> Unit,
) {
    var topic by remember { mutableStateOf("") }
    var resource by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Learning Topic") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic / Concept") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = resource,
                    onValueChange = { resource = it },
                    label = { Text("Resource / Reference (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        topic,
                        resource.ifBlank { null },
                        notes.ifBlank { null },
                        selectedDomainId,
                    )
                },
                enabled = topic.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun LearningUpdateDialog(
    item: LearningItem,
    onDismiss: () -> Unit,
    onConfirm: (status: LearningStatus, progressPercent: Int) -> Unit,
) {
    var status by remember(item) { mutableStateOf(item.status) }
    var progressText by remember(item) { mutableStateOf(item.progressPercent.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update: ${item.topic}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedPillRow(
                    options = listOf(
                        LearningStatus.TO_LEARN to "To Learn",
                        LearningStatus.IN_PROGRESS to "Learning",
                        LearningStatus.COMPLETED to "Done",
                    ),
                    selected = status,
                    onSelect = { status = it },
                )
                OutlinedTextField(
                    value = progressText,
                    onValueChange = { progressText = it },
                    label = { Text("Progress (0-100)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val pct = progressText.toIntOrNull()?.coerceIn(0, 100)
            TextButton(
                onClick = { onConfirm(status, pct ?: 0) },
                enabled = pct != null,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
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
    var name by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(SkillProficiencyLevel.BEGINNER) }
    var notes by remember { mutableStateOf("") }
    var selectedDomainId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Skill / Competency") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Skill Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                SegmentedPillRow(
                    options = listOf(
                        SkillProficiencyLevel.BEGINNER to "Beginner",
                        SkillProficiencyLevel.COMPETENT to "Competent",
                        SkillProficiencyLevel.ADVANCED to "Advanced",
                    ),
                    selected = level,
                    onSelect = { level = it },
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Practice Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OptionalLifeDomainSelector(
                    domains = domains,
                    selectedDomainId = selectedDomainId,
                    onSelect = { selectedDomainId = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, level, notes.ifBlank { null }, selectedDomainId) },
                enabled = name.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun SkillLevelDialog(
    skill: SkillCompetency,
    onDismiss: () -> Unit,
    onConfirm: (SkillProficiencyLevel) -> Unit,
) {
    var level by remember(skill) { mutableStateOf(skill.level) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Level: ${skill.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentedPillRow(
                    options = listOf(
                        SkillProficiencyLevel.BEGINNER to "Beginner",
                        SkillProficiencyLevel.DEVELOPING to "Developing",
                        SkillProficiencyLevel.COMPETENT to "Competent",
                    ),
                    selected = level,
                    onSelect = { level = it },
                )
                SegmentedPillRow(
                    options = listOf(
                        SkillProficiencyLevel.PROFICIENT to "Proficient",
                        SkillProficiencyLevel.ADVANCED to "Advanced",
                    ),
                    selected = level,
                    onSelect = { level = it },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(level) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
