package com.personalos.data.local.mapper

import com.personalos.data.local.entity.GoalEntity
import com.personalos.data.local.entity.GoalWithMilestonesRelation
import com.personalos.data.local.entity.JournalEntryEntity
import com.personalos.data.local.entity.LearningItemEntity
import com.personalos.data.local.entity.LifeDomainEntity
import com.personalos.data.local.entity.MilestoneEntity
import com.personalos.data.local.entity.PersonalValueEntity
import com.personalos.data.local.entity.ReflectionEntryEntity
import com.personalos.data.local.entity.SkillCompetencyEntity
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.GoalWithMilestones
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel

fun LifeDomainEntity.toDomain(): LifeDomain = LifeDomain(
    id = id,
    name = name,
    mission = mission,
    description = description,
    colorToken = colorToken,
    sortOrder = sortOrder,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun LifeDomain.toEntity(): LifeDomainEntity = LifeDomainEntity(
    id = id,
    name = name,
    mission = mission,
    description = description,
    colorToken = colorToken,
    sortOrder = sortOrder,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun PersonalValueEntity.toDomain(): PersonalValue = PersonalValue(
    id = id,
    title = title,
    description = description,
    sortOrder = sortOrder,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun PersonalValue.toEntity(): PersonalValueEntity = PersonalValueEntity(
    id = id,
    title = title,
    description = description,
    sortOrder = sortOrder,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun GoalEntity.toDomain(): Goal = Goal(
    id = id,
    title = title,
    description = description,
    lifeDomainId = lifeDomainId,
    targetDate = targetDate,
    status = GoalStatus.valueOf(status),
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    title = title,
    description = description,
    lifeDomainId = lifeDomainId,
    targetDate = targetDate,
    status = status.name,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun MilestoneEntity.toDomain(): Milestone = Milestone(
    id = id,
    goalId = goalId,
    title = title,
    targetDate = targetDate,
    isCompleted = isCompleted,
    completedAt = completedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Milestone.toEntity(): MilestoneEntity = MilestoneEntity(
    id = id,
    goalId = goalId,
    title = title,
    targetDate = targetDate,
    isCompleted = isCompleted,
    completedAt = completedAt,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun GoalWithMilestonesRelation.toDomain(): GoalWithMilestones = GoalWithMilestones(
    goal = goal.toDomain(),
    milestones = milestones
        .sortedWith(compareBy<MilestoneEntity>({ it.sortOrder }, { it.createdAt }))
        .map { it.toDomain() },
)

fun JournalEntryEntity.toDomain(): JournalEntry = JournalEntry(
    id = id,
    date = date,
    title = title,
    content = content,
    moodTag = moodTag,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    date = date,
    title = title,
    content = content,
    moodTag = moodTag,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReflectionEntryEntity.toDomain(): ReflectionEntry = ReflectionEntry(
    id = id,
    date = date,
    templateType = ReflectionTemplateType.valueOf(templateType),
    title = title,
    promptsSummary = promptsSummary,
    responseContent = responseContent,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReflectionEntry.toEntity(): ReflectionEntryEntity = ReflectionEntryEntity(
    id = id,
    date = date,
    templateType = templateType.name,
    title = title,
    promptsSummary = promptsSummary,
    responseContent = responseContent,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun LearningItemEntity.toDomain(): LearningItem = LearningItem(
    id = id,
    topic = topic,
    resourceReference = resourceReference,
    notes = notes,
    status = LearningStatus.valueOf(status),
    progressPercent = progressPercent,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun LearningItem.toEntity(): LearningItemEntity = LearningItemEntity(
    id = id,
    topic = topic,
    resourceReference = resourceReference,
    notes = notes,
    status = status.name,
    progressPercent = progressPercent,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun SkillCompetencyEntity.toDomain(): SkillCompetency = SkillCompetency(
    id = id,
    name = name,
    level = SkillProficiencyLevel.valueOf(level),
    practiceNotes = practiceNotes,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun SkillCompetency.toEntity(): SkillCompetencyEntity = SkillCompetencyEntity(
    id = id,
    name = name,
    level = level.name,
    practiceNotes = practiceNotes,
    lifeDomainId = lifeDomainId,
    goalId = goalId,
    isArchived = isArchived,
    archivedAt = archivedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
