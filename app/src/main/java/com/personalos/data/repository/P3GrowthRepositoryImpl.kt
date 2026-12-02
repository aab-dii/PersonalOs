package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.IdGenerator
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.dao.P3GrowthDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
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
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.domain.model.growth.SuggestedLifeDomains
import com.personalos.domain.repository.P3GrowthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class P3GrowthRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val appMetadataDao: AppMetadataDao,
    private val p3GrowthDao: P3GrowthDao,
) : P3GrowthRepository {

    override fun observeLifeVision(): Flow<String> = appMetadataDao
        .observeByKey(P3GrowthRepository.KEY_LIFE_VISION_STATEMENT)
        .map { it?.value.orEmpty() }

    override suspend fun saveLifeVision(statement: String, nowMillis: Long) {
        val trimmed = statement.trim()
        if (trimmed.isEmpty()) {
            appMetadataDao.deleteByKey(P3GrowthRepository.KEY_LIFE_VISION_STATEMENT)
        } else {
            appMetadataDao.upsert(
                AppMetadataEntity(
                    key = P3GrowthRepository.KEY_LIFE_VISION_STATEMENT,
                    value = trimmed,
                    updatedAt = nowMillis,
                ),
            )
        }
    }

    override fun observeActivePersonalValues(): Flow<List<PersonalValue>> =
        p3GrowthDao.observeActivePersonalValues().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertPersonalValue(value: PersonalValue) {
        p3GrowthDao.upsertPersonalValue(value.toEntity())
    }

    override suspend fun archivePersonalValue(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getPersonalValueById(id)?.toDomain() ?: return
        p3GrowthDao.upsertPersonalValue(existing.archive(nowMillis).toEntity())
    }

    override fun observeActiveLifeDomains(): Flow<List<LifeDomain>> =
        p3GrowthDao.observeActiveLifeDomains().map { list -> list.map { it.toDomain() } }

    override fun observeAllLifeDomains(): Flow<List<LifeDomain>> =
        p3GrowthDao.observeAllLifeDomains().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertLifeDomain(domain: LifeDomain) {
        p3GrowthDao.upsertLifeDomain(domain.toEntity())
    }

    override suspend fun seedSuggestedLifeDomains(nowMillis: Long): Int = database.withTransaction {
        val existing = p3GrowthDao.getAllLifeDomains()
        val existingNames = existing.map { it.name.trim().lowercase() }.toMutableSet()
        var inserted = 0
        val nextBaseOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        SuggestedLifeDomains.NAMES.forEachIndexed { index, name ->
            if (name.lowercase() !in existingNames) {
                val domain = LifeDomain(
                    id = IdGenerator.newId(),
                    name = name,
                    mission = null,
                    description = null,
                    sortOrder = nextBaseOrder + index,
                    createdAt = nowMillis,
                    updatedAt = nowMillis,
                )
                p3GrowthDao.upsertLifeDomain(domain.toEntity())
                existingNames += name.lowercase()
                inserted++
            }
        }
        inserted
    }

    override suspend fun archiveLifeDomain(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getLifeDomainById(id)?.toDomain() ?: return
        p3GrowthDao.upsertLifeDomain(existing.archive(nowMillis).toEntity())
    }

    override fun observeActiveGoalsWithMilestones(): Flow<List<GoalWithMilestones>> =
        p3GrowthDao.observeActiveGoalsWithMilestones().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertGoal(goal: Goal) {
        p3GrowthDao.upsertGoal(goal.toEntity())
    }

    override suspend fun updateGoalStatus(goalId: String, status: GoalStatus, nowMillis: Long) {
        val existing = p3GrowthDao.getGoalById(goalId)?.toDomain() ?: return
        val updated = if (status == GoalStatus.ARCHIVED) {
            existing.archive(nowMillis)
        } else {
            existing.copy(status = status, isArchived = false, archivedAt = null, updatedAt = nowMillis)
        }
        p3GrowthDao.upsertGoal(updated.toEntity())
    }

    override suspend fun archiveGoal(goalId: String, nowMillis: Long) {
        val existing = p3GrowthDao.getGoalById(goalId)?.toDomain() ?: return
        p3GrowthDao.upsertGoal(existing.archive(nowMillis).toEntity())
    }

    override suspend fun upsertMilestone(milestone: Milestone) {
        p3GrowthDao.upsertMilestone(milestone.toEntity())
    }

    override suspend fun toggleMilestoneCompleted(milestoneId: String, nowMillis: Long) {
        val existing = p3GrowthDao.getMilestoneById(milestoneId)?.toDomain() ?: return
        val newCompleted = !existing.isCompleted
        p3GrowthDao.upsertMilestone(
            existing.copy(
                isCompleted = newCompleted,
                completedAt = if (newCompleted) nowMillis else null,
                updatedAt = nowMillis,
            ).toEntity(),
        )
    }

    override fun observeActiveJournalEntries(): Flow<List<JournalEntry>> =
        p3GrowthDao.observeActiveJournalEntries().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertJournalEntry(entry: JournalEntry) {
        p3GrowthDao.upsertJournalEntry(entry.toEntity())
    }

    override suspend fun archiveJournalEntry(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getJournalEntryById(id)?.toDomain() ?: return
        p3GrowthDao.upsertJournalEntry(existing.archive(nowMillis).toEntity())
    }

    override fun observeActiveReflections(): Flow<List<ReflectionEntry>> =
        p3GrowthDao.observeActiveReflections().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertReflectionEntry(entry: ReflectionEntry) {
        p3GrowthDao.upsertReflectionEntry(entry.toEntity())
    }

    override suspend fun archiveReflectionEntry(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getReflectionEntryById(id)?.toDomain() ?: return
        p3GrowthDao.upsertReflectionEntry(existing.archive(nowMillis).toEntity())
    }

    override fun observeActiveLearningItems(): Flow<List<LearningItem>> =
        p3GrowthDao.observeActiveLearningItems().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertLearningItem(item: LearningItem) {
        p3GrowthDao.upsertLearningItem(item.toEntity())
    }

    override suspend fun updateLearningProgress(
        itemId: String,
        status: LearningStatus,
        progressPercent: Int,
        nowMillis: Long,
    ) {
        val existing = p3GrowthDao.getLearningItemById(itemId)?.toDomain() ?: return
        val clamped = progressPercent.coerceIn(0, 100)
        val updated = if (status == LearningStatus.ARCHIVED) {
            existing.archive(nowMillis)
        } else {
            existing.copy(
                status = status,
                progressPercent = if (status == LearningStatus.COMPLETED) 100 else clamped,
                isArchived = false,
                archivedAt = null,
                updatedAt = nowMillis,
            )
        }
        p3GrowthDao.upsertLearningItem(updated.toEntity())
    }

    override suspend fun archiveLearningItem(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getLearningItemById(id)?.toDomain() ?: return
        p3GrowthDao.upsertLearningItem(existing.archive(nowMillis).toEntity())
    }

    override fun observeActiveSkills(): Flow<List<SkillCompetency>> =
        p3GrowthDao.observeActiveSkills().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertSkill(skill: SkillCompetency) {
        p3GrowthDao.upsertSkillCompetency(skill.toEntity())
    }

    override suspend fun updateSkillLevel(
        skillId: String,
        level: SkillProficiencyLevel,
        nowMillis: Long,
    ) {
        val existing = p3GrowthDao.getSkillById(skillId)?.toDomain() ?: return
        p3GrowthDao.upsertSkillCompetency(
            existing.copy(level = level, updatedAt = nowMillis).toEntity(),
        )
    }

    override suspend fun archiveSkill(id: String, nowMillis: Long) {
        val existing = p3GrowthDao.getSkillById(id)?.toDomain() ?: return
        p3GrowthDao.upsertSkillCompetency(existing.archive(nowMillis).toEntity())
    }
}
