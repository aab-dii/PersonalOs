package com.personalos.domain.model.growth

import com.personalos.core.common.DateTimeUtils

object SuggestedLifeDomains {
    val NAMES: List<String> = listOf(
        "Career & Professional",
        "Knowledge & Intellectual Growth",
        "Financial Independence",
        "Physical & Mental Wellbeing",
        "Spirituality & Character",
        "Family & Relationships",
        "Personal Development & Lifestyle",
        "Contribution & Legacy",
    )

    fun createStarterDomains(
        nowMillis: Long,
        idGenerator: () -> String,
    ): List<LifeDomain> = NAMES.mapIndexed { index, name ->
        LifeDomain(
            id = idGenerator(),
            name = name,
            mission = null,
            description = null,
            colorToken = null,
            sortOrder = index,
            isArchived = false,
            archivedAt = null,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
    }
}

data class LifeDomain(
    val id: String,
    val name: String,
    val mission: String? = null,
    val description: String? = null,
    val colorToken: String? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "LifeDomain id must not be blank" }
        require(name.isNotBlank()) { "LifeDomain name must not be blank" }
        require(!isArchived || archivedAt != null) {
            "Archived LifeDomain must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): LifeDomain = copy(
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )

    fun unarchive(nowMillis: Long): LifeDomain = copy(
        isArchived = false,
        archivedAt = null,
        updatedAt = nowMillis,
    )
}

data class PersonalValue(
    val id: String,
    val title: String,
    val description: String? = null,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "PersonalValue id must not be blank" }
        require(title.isNotBlank()) { "PersonalValue title must not be blank" }
        require(!isArchived || archivedAt != null) {
            "Archived PersonalValue must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): PersonalValue = copy(
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}

enum class GoalStatus {
    ACTIVE,
    COMPLETED,
    PAUSED,
    ARCHIVED,
}

data class Goal(
    val id: String,
    val title: String,
    val description: String? = null,
    val lifeDomainId: String? = null,
    val targetDate: String? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "Goal id must not be blank" }
        require(title.isNotBlank()) { "Goal title must not be blank" }
        if (targetDate != null) {
            DateTimeUtils.parseIsoDate(targetDate)
        }
        require(!isArchived || archivedAt != null) {
            "Archived Goal must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): Goal = copy(
        status = GoalStatus.ARCHIVED,
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}

data class Milestone(
    val id: String,
    val goalId: String,
    val title: String,
    val targetDate: String? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "Milestone id must not be blank" }
        require(goalId.isNotBlank()) { "Milestone goalId must not be blank" }
        require(title.isNotBlank()) { "Milestone title must not be blank" }
        if (targetDate != null) {
            DateTimeUtils.parseIsoDate(targetDate)
        }
    }
}

data class GoalWithMilestones(
    val goal: Goal,
    val milestones: List<Milestone> = emptyList(),
) {
    val completedCount: Int get() = milestones.count { it.isCompleted }
    val totalCount: Int get() = milestones.size
    val progressFraction: Float
        get() = if (milestones.isEmpty()) {
            if (goal.status == GoalStatus.COMPLETED) 1f else 0f
        } else {
            completedCount.toFloat() / totalCount.toFloat()
        }
}

data class JournalEntry(
    val id: String,
    val date: String,
    val title: String? = null,
    val content: String,
    val moodTag: String? = null,
    val lifeDomainId: String? = null,
    val goalId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "JournalEntry id must not be blank" }
        require(content.isNotBlank()) { "JournalEntry content must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(!isArchived || archivedAt != null) {
            "Archived JournalEntry must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): JournalEntry = copy(
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}

enum class ReflectionTemplateType(
    val displayName: String,
    val defaultPrompt: String,
) {
    DAILY_REFLECTION(
        displayName = "Daily Reflection",
        defaultPrompt = "What went well today? What felt challenging? What is one intention for tomorrow?",
    ),
    WEEKLY_REVIEW(
        displayName = "Weekly Review",
        defaultPrompt = "Key wins this week, habits & schedule balance, and focus for next week.",
    ),
    GOAL_REVIEW(
        displayName = "Goal Review",
        defaultPrompt = "Milestone progress, current obstacles, and next concrete step.",
    ),
    LIFE_DOMAIN_REVIEW(
        displayName = "Life Domain Review",
        defaultPrompt = "How balanced and aligned does this domain feel right now? What needs attention?",
    ),
}

data class ReflectionEntry(
    val id: String,
    val date: String,
    val templateType: ReflectionTemplateType,
    val title: String,
    val promptsSummary: String = templateType.defaultPrompt,
    val responseContent: String,
    val lifeDomainId: String? = null,
    val goalId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "ReflectionEntry id must not be blank" }
        require(title.isNotBlank()) { "ReflectionEntry title must not be blank" }
        require(responseContent.isNotBlank()) { "ReflectionEntry responseContent must not be blank" }
        DateTimeUtils.parseIsoDate(date)
        require(!isArchived || archivedAt != null) {
            "Archived ReflectionEntry must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): ReflectionEntry = copy(
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}

enum class LearningStatus {
    TO_LEARN,
    IN_PROGRESS,
    COMPLETED,
    ARCHIVED,
}

data class LearningItem(
    val id: String,
    val topic: String,
    val resourceReference: String? = null,
    val notes: String? = null,
    val status: LearningStatus = LearningStatus.TO_LEARN,
    val progressPercent: Int = 0,
    val lifeDomainId: String? = null,
    val goalId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "LearningItem id must not be blank" }
        require(topic.isNotBlank()) { "LearningItem topic must not be blank" }
        require(progressPercent in 0..100) { "LearningItem progressPercent must be in 0..100" }
        require(!isArchived || archivedAt != null) {
            "Archived LearningItem must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): LearningItem = copy(
        status = LearningStatus.ARCHIVED,
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}

enum class SkillProficiencyLevel(
    val rank: Int,
    val label: String,
) {
    BEGINNER(1, "Beginner"),
    DEVELOPING(2, "Developing"),
    COMPETENT(3, "Competent"),
    PROFICIENT(4, "Proficient"),
    ADVANCED(5, "Advanced"),
}

data class SkillCompetency(
    val id: String,
    val name: String,
    val level: SkillProficiencyLevel = SkillProficiencyLevel.BEGINNER,
    val practiceNotes: String? = null,
    val lifeDomainId: String? = null,
    val goalId: String? = null,
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(id.isNotBlank()) { "SkillCompetency id must not be blank" }
        require(name.isNotBlank()) { "SkillCompetency name must not be blank" }
        require(!isArchived || archivedAt != null) {
            "Archived SkillCompetency must persist archivedAt timestamp"
        }
    }

    fun archive(nowMillis: Long): SkillCompetency = copy(
        isArchived = true,
        archivedAt = nowMillis,
        updatedAt = nowMillis,
    )
}
