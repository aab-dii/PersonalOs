package com.personalos.domain.repository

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
import kotlinx.coroutines.flow.Flow

interface P3GrowthRepository {
    // Life Vision (optional in Profile)
    fun observeLifeVision(): Flow<String>
    suspend fun saveLifeVision(statement: String, nowMillis: Long)

    // Personal Values & Principles (optional in Profile)
    fun observeActivePersonalValues(): Flow<List<PersonalValue>>
    suspend fun upsertPersonalValue(value: PersonalValue)
    suspend fun archivePersonalValue(id: String, nowMillis: Long)

    // Customizable Life Domains
    fun observeActiveLifeDomains(): Flow<List<LifeDomain>>
    fun observeAllLifeDomains(): Flow<List<LifeDomain>>
    suspend fun upsertLifeDomain(domain: LifeDomain)
    suspend fun seedSuggestedLifeDomains(nowMillis: Long): Int
    suspend fun archiveLifeDomain(id: String, nowMillis: Long)

    // Goals & Milestones
    fun observeActiveGoalsWithMilestones(): Flow<List<GoalWithMilestones>>
    suspend fun upsertGoal(goal: Goal)
    suspend fun updateGoalStatus(goalId: String, status: GoalStatus, nowMillis: Long)
    suspend fun archiveGoal(goalId: String, nowMillis: Long)
    suspend fun upsertMilestone(milestone: Milestone)
    suspend fun toggleMilestoneCompleted(milestoneId: String, nowMillis: Long)

    // Journal
    fun observeActiveJournalEntries(): Flow<List<JournalEntry>>
    suspend fun upsertJournalEntry(entry: JournalEntry)
    suspend fun archiveJournalEntry(id: String, nowMillis: Long)

    // Structured Reflections
    fun observeActiveReflections(): Flow<List<ReflectionEntry>>
    suspend fun upsertReflectionEntry(entry: ReflectionEntry)
    suspend fun archiveReflectionEntry(id: String, nowMillis: Long)

    // Learning Tracker
    fun observeActiveLearningItems(): Flow<List<LearningItem>>
    suspend fun upsertLearningItem(item: LearningItem)
    suspend fun updateLearningProgress(
        itemId: String,
        status: LearningStatus,
        progressPercent: Int,
        nowMillis: Long,
    )
    suspend fun archiveLearningItem(id: String, nowMillis: Long)

    // Skills & Competencies
    fun observeActiveSkills(): Flow<List<SkillCompetency>>
    suspend fun upsertSkill(skill: SkillCompetency)
    suspend fun updateSkillLevel(skillId: String, level: SkillProficiencyLevel, nowMillis: Long)
    suspend fun archiveSkill(id: String, nowMillis: Long)

    companion object {
        const val KEY_LIFE_VISION_STATEMENT = "life_vision_statement"
    }
}
