package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.personalos.data.local.entity.GoalEntity
import com.personalos.data.local.entity.GoalWithMilestonesRelation
import com.personalos.data.local.entity.JournalEntryEntity
import com.personalos.data.local.entity.LearningItemEntity
import com.personalos.data.local.entity.LifeDomainEntity
import com.personalos.data.local.entity.MilestoneEntity
import com.personalos.data.local.entity.PersonalValueEntity
import com.personalos.data.local.entity.ReflectionEntryEntity
import com.personalos.data.local.entity.SkillCompetencyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface P3GrowthDao {
    // Life Domains
    @Upsert
    suspend fun upsertLifeDomain(entity: LifeDomainEntity)

    @Query("SELECT * FROM life_domains WHERE is_archived = 0 ORDER BY sort_order ASC, created_at ASC")
    fun observeActiveLifeDomains(): Flow<List<LifeDomainEntity>>

    @Query("SELECT * FROM life_domains ORDER BY sort_order ASC, created_at ASC")
    fun observeAllLifeDomains(): Flow<List<LifeDomainEntity>>

    @Query("SELECT * FROM life_domains WHERE id = :id LIMIT 1")
    suspend fun getLifeDomainById(id: String): LifeDomainEntity?

    @Query("SELECT * FROM life_domains ORDER BY sort_order ASC, created_at ASC")
    suspend fun getAllLifeDomains(): List<LifeDomainEntity>

    @Query("DELETE FROM life_domains")
    suspend fun deleteAllLifeDomains()

    // Personal Values
    @Upsert
    suspend fun upsertPersonalValue(entity: PersonalValueEntity)

    @Query("SELECT * FROM personal_values WHERE is_archived = 0 ORDER BY sort_order ASC, created_at ASC")
    fun observeActivePersonalValues(): Flow<List<PersonalValueEntity>>

    @Query("SELECT * FROM personal_values WHERE id = :id LIMIT 1")
    suspend fun getPersonalValueById(id: String): PersonalValueEntity?

    @Query("SELECT * FROM personal_values ORDER BY sort_order ASC, created_at ASC")
    suspend fun getAllPersonalValues(): List<PersonalValueEntity>

    @Query("DELETE FROM personal_values")
    suspend fun deleteAllPersonalValues()

    // Goals & Milestones
    @Upsert
    suspend fun upsertGoal(entity: GoalEntity)

    @Upsert
    suspend fun upsertMilestone(entity: MilestoneEntity)

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: String): GoalEntity?

    @Query("SELECT * FROM milestones WHERE id = :id LIMIT 1")
    suspend fun getMilestoneById(id: String): MilestoneEntity?

    @Transaction
    @Query("SELECT * FROM goals WHERE is_archived = 0 ORDER BY created_at DESC")
    fun observeActiveGoalsWithMilestones(): Flow<List<GoalWithMilestonesRelation>>

    @Query("SELECT * FROM goals ORDER BY created_at ASC")
    suspend fun getAllGoals(): List<GoalEntity>

    @Query("SELECT * FROM milestones ORDER BY goal_id ASC, sort_order ASC, created_at ASC")
    suspend fun getAllMilestones(): List<MilestoneEntity>

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: String)

    @Query("DELETE FROM milestones")
    suspend fun deleteAllMilestones()

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    // Journal Entries
    @Upsert
    suspend fun upsertJournalEntry(entity: JournalEntryEntity)

    @Query("SELECT * FROM journal_entries WHERE is_archived = 0 ORDER BY date DESC, created_at DESC")
    fun observeActiveJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getJournalEntryById(id: String): JournalEntryEntity?

    @Query("SELECT * FROM journal_entries ORDER BY date ASC, created_at ASC")
    suspend fun getAllJournalEntries(): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries")
    suspend fun deleteAllJournalEntries()

    // Reflection Entries
    @Upsert
    suspend fun upsertReflectionEntry(entity: ReflectionEntryEntity)

    @Query("SELECT * FROM reflection_entries WHERE is_archived = 0 ORDER BY date DESC, created_at DESC")
    fun observeActiveReflections(): Flow<List<ReflectionEntryEntity>>

    @Query("SELECT * FROM reflection_entries WHERE id = :id LIMIT 1")
    suspend fun getReflectionEntryById(id: String): ReflectionEntryEntity?

    @Query("SELECT * FROM reflection_entries ORDER BY date ASC, created_at ASC")
    suspend fun getAllReflectionEntries(): List<ReflectionEntryEntity>

    @Query("DELETE FROM reflection_entries")
    suspend fun deleteAllReflectionEntries()

    // Learning Items
    @Upsert
    suspend fun upsertLearningItem(entity: LearningItemEntity)

    @Query("SELECT * FROM learning_items WHERE is_archived = 0 ORDER BY created_at DESC")
    fun observeActiveLearningItems(): Flow<List<LearningItemEntity>>

    @Query("SELECT * FROM learning_items WHERE id = :id LIMIT 1")
    suspend fun getLearningItemById(id: String): LearningItemEntity?

    @Query("SELECT * FROM learning_items ORDER BY created_at ASC")
    suspend fun getAllLearningItems(): List<LearningItemEntity>

    @Query("DELETE FROM learning_items")
    suspend fun deleteAllLearningItems()

    // Skills & Competencies
    @Upsert
    suspend fun upsertSkillCompetency(entity: SkillCompetencyEntity)

    @Query("SELECT * FROM skill_competencies WHERE is_archived = 0 ORDER BY name ASC, created_at ASC")
    fun observeActiveSkills(): Flow<List<SkillCompetencyEntity>>

    @Query("SELECT * FROM skill_competencies WHERE id = :id LIMIT 1")
    suspend fun getSkillById(id: String): SkillCompetencyEntity?

    @Query("SELECT * FROM skill_competencies ORDER BY name ASC, created_at ASC")
    suspend fun getAllSkills(): List<SkillCompetencyEntity>

    @Query("DELETE FROM skill_competencies")
    suspend fun deleteAllSkills()
}
