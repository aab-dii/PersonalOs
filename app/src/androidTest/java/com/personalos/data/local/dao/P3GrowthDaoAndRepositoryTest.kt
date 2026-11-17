package com.personalos.data.local.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.repository.P3GrowthRepositoryImpl
import com.personalos.domain.model.growth.Goal
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.JournalEntry
import com.personalos.domain.model.growth.LearningItem
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.Milestone
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.domain.model.growth.ReflectionEntry
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillCompetency
import com.personalos.domain.model.growth.SkillProficiencyLevel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class P3GrowthDaoAndRepositoryTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var repository: P3GrowthRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PersonalOSDatabase::class.java,
        )
            .allowMainThreadQueries()
            .addCallback(
                object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        db.execSQL("PRAGMA foreign_keys = ON")
                    }
                },
            )
            .build()

        repository = P3GrowthRepositoryImpl(
            database = database,
            appMetadataDao = database.appMetadataDao(),
            p3GrowthDao = database.p3GrowthDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun lifeDirectionDomainsGoalsJournalReflectionLearningAndSkills_persistAndArchiveNonDestructively() = runTest {
        // Vision & Values (optional)
        repository.saveLifeVision("Lead a thoughtful and balanced life", 1_000L)
        assertEquals("Lead a thoughtful and balanced life", repository.observeLifeVision().first())

        repository.upsertPersonalValue(
            PersonalValue(id = "val-1", title = "Integrity", createdAt = 1_000L, updatedAt = 1_000L),
        )
        assertEquals(1, repository.observeActivePersonalValues().first().size)

        // Seed 8 Life Domains idempotently
        val seededFirst = repository.seedSuggestedLifeDomains(1_000L)
        val seededSecond = repository.seedSuggestedLifeDomains(2_000L)
        assertEquals(8, seededFirst)
        assertEquals(0, seededSecond)
        val firstDomainId = repository.observeActiveLifeDomains().first().first().id

        // Goal + Milestones (with optional domain and progress toggle)
        repository.upsertGoal(
            Goal(
                id = "goal-1",
                title = "Complete Research Paper",
                lifeDomainId = firstDomainId,
                status = GoalStatus.ACTIVE,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        repository.upsertMilestone(
            Milestone(
                id = "ms-1",
                goalId = "goal-1",
                title = "Draft Outline",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        repository.toggleMilestoneCompleted("ms-1", 2_000L)
        val goals = repository.observeActiveGoalsWithMilestones().first()
        assertEquals(1, goals.size)
        assertTrue(goals.first().milestones.first().isCompleted)

        // Unlinked Journal, Reflection, Learning, Skill (flexible by design)
        repository.upsertJournalEntry(
            JournalEntry(id = "j-1", date = "2026-11-17", content = "Clear focus today", createdAt = 1_000L, updatedAt = 1_000L),
        )
        repository.upsertReflectionEntry(
            ReflectionEntry(
                id = "r-1",
                date = "2026-11-17",
                templateType = ReflectionTemplateType.WEEKLY_REVIEW,
                title = "Week 46",
                responseContent = "Steady habit rhythm.",
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        repository.upsertLearningItem(
            LearningItem(
                id = "l-1",
                topic = "Systems Thinking",
                status = LearningStatus.IN_PROGRESS,
                progressPercent = 40,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        repository.upsertSkill(
            SkillCompetency(
                id = "s-1",
                name = "Technical Writing",
                level = SkillProficiencyLevel.COMPETENT,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )

        assertEquals(1, repository.observeActiveJournalEntries().first().size)
        assertEquals(1, repository.observeActiveReflections().first().size)
        assertEquals(1, repository.observeActiveLearningItems().first().size)
        assertEquals(1, repository.observeActiveSkills().first().size)

        // Archiving Life Domain hides it from active stream while preserving Goal record
        repository.archiveLifeDomain(firstDomainId, 3_000L)
        assertEquals(7, repository.observeActiveLifeDomains().first().size)
        assertEquals(1, repository.observeActiveGoalsWithMilestones().first().size)
    }
}
