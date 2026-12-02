package com.personalos.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "life_domains",
    indices = [
        Index(value = ["is_archived", "sort_order"]),
    ],
)
data class LifeDomainEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "mission")
    val mission: String? = null,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "color_token")
    val colorToken: String?,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "personal_values",
    indices = [
        Index(value = ["is_archived", "sort_order"]),
    ],
)
data class PersonalValueEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "goals",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["life_domain_id"]),
        Index(value = ["is_archived", "status"]),
    ],
)
data class GoalEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "description")
    val description: String?,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String?,
    @ColumnInfo(name = "target_date")
    val targetDate: String?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["goal_id", "sort_order"]),
    ],
)
data class MilestoneEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "goal_id")
    val goalId: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "target_date")
    val targetDate: String?,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
    @ColumnInfo(name = "completed_at")
    val completedAt: Long?,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

data class GoalWithMilestonesRelation(
    @Embedded
    val goal: GoalEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "goal_id",
    )
    val milestones: List<MilestoneEntity>,
)

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["date", "created_at"]),
        Index(value = ["life_domain_id"]),
        Index(value = ["goal_id"]),
    ],
)
data class JournalEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "title")
    val title: String?,
    @ColumnInfo(name = "content")
    val content: String,
    @ColumnInfo(name = "mood_tag")
    val moodTag: String?,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String?,
    @ColumnInfo(name = "goal_id")
    val goalId: String?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "reflection_entries",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["date", "created_at"]),
        Index(value = ["template_type"]),
        Index(value = ["life_domain_id"]),
        Index(value = ["goal_id"]),
    ],
)
data class ReflectionEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "template_type")
    val templateType: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "prompts_summary")
    val promptsSummary: String,
    @ColumnInfo(name = "response_content")
    val responseContent: String,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String?,
    @ColumnInfo(name = "goal_id")
    val goalId: String?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "learning_items",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["is_archived", "status"]),
        Index(value = ["life_domain_id"]),
        Index(value = ["goal_id"]),
    ],
)
data class LearningItemEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "topic")
    val topic: String,
    @ColumnInfo(name = "resource_reference")
    val resourceReference: String?,
    @ColumnInfo(name = "notes")
    val notes: String?,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "progress_percent")
    val progressPercent: Int,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String?,
    @ColumnInfo(name = "goal_id")
    val goalId: String?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "skill_competencies",
    foreignKeys = [
        ForeignKey(
            entity = LifeDomainEntity::class,
            parentColumns = ["id"],
            childColumns = ["life_domain_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["is_archived", "name"]),
        Index(value = ["life_domain_id"]),
        Index(value = ["goal_id"]),
    ],
)
data class SkillCompetencyEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "level")
    val level: String,
    @ColumnInfo(name = "practice_notes")
    val practiceNotes: String?,
    @ColumnInfo(name = "life_domain_id")
    val lifeDomainId: String?,
    @ColumnInfo(name = "goal_id")
    val goalId: String?,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean,
    @ColumnInfo(name = "archived_at")
    val archivedAt: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)
