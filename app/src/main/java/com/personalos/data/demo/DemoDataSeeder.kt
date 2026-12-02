package com.personalos.data.demo

import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.TimeProvider
import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.EventStatus
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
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
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.HabitRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TimeBlockRepository
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Populates a cohesive, offline-first dummy dataset modeled after the FigCraft blueprint
 * so every screen, state, chart, and detail view can be explored immediately.
 */
@Singleton
class DemoDataSeeder @Inject constructor(
    private val appMetadataDao: AppMetadataDao,
    private val timeBlockRepository: TimeBlockRepository,
    private val eventRepository: EventRepository,
    private val actualActivityRepository: ActualActivityRepository,
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val p3GrowthRepository: P3GrowthRepository,
    private val completeTimeBlockUseCase: CompleteTimeBlockUseCase,
    private val timeProvider: TimeProvider,
) {
    fun isRunningInstrumentationTest(): Boolean = runCatching {
        val clazz = Class.forName("androidx.test.platform.app.InstrumentationRegistry")
        clazz.getMethod("getInstrumentation").invoke(null) != null
    }.getOrDefault(false)

    suspend fun seedIfEmptyOnLaunch(): Boolean {
        if (isRunningInstrumentationTest()) return false
        if (appMetadataDao.getByKey(KEY_DEMO_SEEDED)?.value == "true") return false
        seedSampleData()
        return true
    }

    suspend fun seedSampleData() {
        val today = timeProvider.todayIsoDate()
        val todayLocal = DateTimeUtils.parseIsoDate(today)
        val zoneId = timeProvider.currentZoneId()
        val now = timeProvider.nowMillis()

        // 1. Life Vision, Values & 8 Starter Life Domains
        p3GrowthRepository.saveLifeVision(
            statement = "Build calm systems for intentional living and steady growth without rigid streak pressure.",
            nowMillis = now,
        )
        listOf(
            Triple("demo-val-clarity", "Clarity", "Protect uninterrupted focus before reactive messages."),
            Triple("demo-val-consistency", "Consistency", "Show up gently every week rather than chasing streaks."),
            Triple("demo-val-autonomy", "Autonomy", "Keep plans supportive, offline-first, and flexible."),
        ).forEachIndexed { idx, (id, title, desc) ->
            p3GrowthRepository.upsertPersonalValue(
                PersonalValue(
                    id = id,
                    title = title,
                    description = desc,
                    sortOrder = idx,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }
        p3GrowthRepository.seedSuggestedLifeDomains(now)
        val domainsByName = p3GrowthRepository.observeActiveLifeDomains().first().associateBy { it.name }
        val careerDomainId = domainsByName["Career & Professional"]?.id
        val wellbeingDomainId = domainsByName["Physical & Mental Wellbeing"]?.id
        val knowledgeDomainId = domainsByName["Knowledge & Intellectual Growth"]?.id
        val lifestyleDomainId = domainsByName["Personal Development & Lifestyle"]?.id

        // 2. Tasks
        val taskDesignUi = Task(
            id = "demo-task-ui",
            title = "Design Personal OS UI",
            description = "Align Fresh Soft Minimal Direction 2 Light and Direction 3 Night tokens.",
            status = TaskStatus.IN_PROGRESS,
            priority = TaskPriority.HIGH,
            deadlineDate = DateTimeUtils.toIsoDate(todayLocal.plusDays(2)),
            createdAt = now,
            updatedAt = now,
        )
        val taskRoomCodec = Task(
            id = "demo-task-codec",
            title = "Refactor Room v6 Backup Codec",
            description = "Ensure P3 entities round-trip cleanly and preserve foreign keys during restore.",
            status = TaskStatus.IN_PROGRESS,
            priority = TaskPriority.HIGH,
            deadlineDate = DateTimeUtils.toIsoDate(todayLocal.plusDays(3)),
            createdAt = now,
            updatedAt = now,
        )
        val taskDesignDocs = Task(
            id = "demo-task-docs",
            title = "Update DESIGN_SYSTEM.md Tokens",
            description = "Document Sky Blue, Ocean Blue, Mint, Butter, Peach, and Lavender usage.",
            status = TaskStatus.NOT_STARTED,
            priority = TaskPriority.MEDIUM,
            deadlineDate = DateTimeUtils.toIsoDate(todayLocal.plusDays(5)),
            createdAt = now,
            updatedAt = now,
        )
        val taskUnitTests = Task(
            id = "demo-task-tests",
            title = "Write Codec Unit Tests",
            description = "Verify backup and template import conflict resolution.",
            status = TaskStatus.COMPLETED,
            priority = TaskPriority.LOW,
            deadlineDate = today,
            createdAt = now,
            updatedAt = now,
        )
        listOf(taskDesignUi, taskRoomCodec, taskDesignDocs, taskUnitTests).forEach {
            taskRepository.upsert(it)
        }

        // 3. Today's TimeBlocks (including one completed atomically -> ActualActivity)
        val existingBlock1 = timeBlockRepository.getById("demo-tb-today-1")
        if (existingBlock1 == null) {
            timeBlockRepository.upsert(
                TimeBlock(
                    id = "demo-tb-today-1",
                    title = "Deep Focus: Architecture",
                    date = today,
                    startAt = toEpochMillis(today, 9, 0, zoneId),
                    endAt = toEpochMillis(today, 10, 30, zoneId),
                    zoneId = zoneId,
                    status = TimeBlockStatus.PLANNED,
                    taskId = taskRoomCodec.id,
                    note = "Protected deep-work block for P3 serialization.",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            completeTimeBlockUseCase("demo-tb-today-1", now)
        } else if (existingBlock1.status != TimeBlockStatus.COMPLETED) {
            completeTimeBlockUseCase(existingBlock1.id, now)
        }

        listOf(
            TimeBlock(
                id = "demo-tb-today-2",
                title = "Weekly Planning Review",
                date = today,
                startAt = toEpochMillis(today, 11, 0, zoneId),
                endAt = toEpochMillis(today, 12, 0, zoneId),
                zoneId = zoneId,
                status = TimeBlockStatus.PLANNED,
                taskId = taskDesignUi.id,
                note = "Review goals, weekly focus, and calm priorities.",
                createdAt = now,
                updatedAt = now,
            ),
            TimeBlock(
                id = "demo-tb-today-3",
                title = "Compose UI Polish & Verification",
                date = today,
                startAt = toEpochMillis(today, 14, 0, zoneId),
                endAt = toEpochMillis(today, 15, 15, zoneId),
                zoneId = zoneId,
                status = TimeBlockStatus.PLANNED,
                taskId = taskDesignUi.id,
                createdAt = now,
                updatedAt = now,
            ),
            TimeBlock(
                id = "demo-tb-today-4",
                title = "Inbox & Notes Triage",
                date = today,
                startAt = toEpochMillis(today, 16, 30, zoneId),
                endAt = toEpochMillis(today, 17, 0, zoneId),
                zoneId = zoneId,
                status = TimeBlockStatus.PLANNED,
                createdAt = now,
                updatedAt = now,
            ),
        ).forEach { timeBlockRepository.upsert(it) }

        // Seed surrounding week days so Calendar Weekly Overview & Rhythm bar chart are rich
        val monday = todayLocal.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekTitles = listOf(
            "Sprint Kickoff & Scoping" to 90L,
            "Theme Palette Audit" to 110L,
            "Database Schema Validation" to 75L,
            "UI Component Showcase" to 105L,
            "Integration & QA Walkthrough" to 85L,
            "Reflective Review & Reading" to 60L,
            "Rest & Mindful Reset" to 45L,
        )
        (0L..6L).forEach { offset ->
            val dayDate = monday.plusDays(offset)
            val iso = DateTimeUtils.toIsoDate(dayDate)
            if (iso != today) {
                val (blockTitle, mins) = weekTitles[offset.toInt()]
                val blockId = "demo-tb-wk-$offset"
                if (timeBlockRepository.getById(blockId) == null) {
                    val status = if (dayDate.isBefore(todayLocal)) {
                        TimeBlockStatus.PLANNED
                    } else {
                        TimeBlockStatus.PLANNED
                    }
                    timeBlockRepository.upsert(
                        TimeBlock(
                            id = blockId,
                            title = blockTitle,
                            date = iso,
                            startAt = toEpochMillis(iso, 9, 30, zoneId),
                            endAt = toEpochMillis(iso, 9, 30, zoneId) + mins * 60_000L,
                            zoneId = zoneId,
                            status = status,
                            taskId = if (offset % 2L == 0L) taskDesignUi.id else taskDesignDocs.id,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                    if (dayDate.isBefore(todayLocal)) {
                        completeTimeBlockUseCase(blockId, now)
                    }
                }
            }
        }

        // 4. Events & Spontaneous ActualActivity
        eventRepository.upsert(
            Event(
                id = "demo-ev-today-1",
                title = "Product Design Sync",
                date = today,
                startAt = toEpochMillis(today, 13, 0, zoneId),
                endAt = toEpochMillis(today, 13, 45, zoneId),
                zoneId = zoneId,
                status = EventStatus.SCHEDULED,
                location = "Study Desk / Online Meet",
                note = "Review Light and Night theme parity.",
                createdAt = now,
                updatedAt = now,
            ),
        )
        eventRepository.upsert(
            Event(
                id = "demo-ev-today-2",
                title = "Community Book Club",
                date = today,
                startAt = toEpochMillis(today, 19, 0, zoneId),
                endAt = toEpochMillis(today, 20, 0, zoneId),
                zoneId = zoneId,
                status = EventStatus.SCHEDULED,
                location = "Local Lounge",
                createdAt = now,
                updatedAt = now,
            ),
        )
        actualActivityRepository.upsert(
            ActualActivity.spontaneous(
                id = "demo-act-walk",
                name = "Evening Mindful Walk",
                date = today,
                durationMillis = 30L * 60_000L,
                zoneId = zoneId,
                nowMillis = now,
                category = "Wellbeing",
                note = "Unplugged outdoor walk between sessions.",
            ),
        )

        // 5. Habits (Binary, Quantity, Duration) + Immutable Target History + Logs
        val yesterday = DateTimeUtils.toIsoDate(todayLocal.minusDays(1))
        val readingEffectiveInitial = DateTimeUtils.toIsoDate(todayLocal.minusDays(14))
        val readingEffectiveUpdated = DateTimeUtils.toIsoDate(todayLocal.minusDays(5))

        if (habitRepository.getById("demo-habit-hydration") == null) {
            habitRepository.createHabitWithInitialTarget(
                habit = Habit(
                    id = "demo-habit-hydration",
                    name = "Morning Hydration",
                    description = "Drink water steadily across the morning and afternoon.",
                    trackingType = HabitTrackingType.QUANTITY,
                    frequency = HabitFrequency.DAILY,
                    unit = "glasses",
                    createdAt = now,
                    updatedAt = now,
                ),
                initialTarget = HabitTargetHistory(
                    id = "demo-th-hydration-1",
                    habitId = "demo-habit-hydration",
                    targetValue = 8.0,
                    frequency = HabitFrequency.DAILY,
                    unit = "glasses",
                    effectiveFrom = readingEffectiveInitial,
                    createdAt = now,
                ),
            )
        }
        habitRepository.recordHabitLog("demo-habit-hydration", yesterday, 8.0, nowMillis = now)
        habitRepository.recordHabitLog("demo-habit-hydration", today, 8.0, nowMillis = now)

        if (habitRepository.getById("demo-habit-reading") == null) {
            habitRepository.createHabitWithInitialTarget(
                habit = Habit(
                    id = "demo-habit-reading",
                    name = "Deep Reading",
                    description = "Read technical docs or non-fiction calmly without rush.",
                    trackingType = HabitTrackingType.DURATION,
                    frequency = HabitFrequency.DAILY,
                    unit = "min",
                    createdAt = now,
                    updatedAt = now,
                ),
                initialTarget = HabitTargetHistory(
                    id = "demo-th-reading-1",
                    habitId = "demo-habit-reading",
                    targetValue = 15.0,
                    frequency = HabitFrequency.DAILY,
                    unit = "min",
                    effectiveFrom = readingEffectiveInitial,
                    createdAt = now,
                ),
            )
            habitRepository.updateHabitTarget(
                habitId = "demo-habit-reading",
                newTargetValue = 30.0,
                frequency = HabitFrequency.DAILY,
                unit = "min",
                effectiveFrom = readingEffectiveUpdated,
                nowMillis = now,
            )
        }
        habitRepository.recordHabitLog("demo-habit-reading", yesterday, 35.0, nowMillis = now)
        habitRepository.recordHabitLog("demo-habit-reading", today, 20.0, nowMillis = now)

        if (habitRepository.getById("demo-habit-stretch") == null) {
            habitRepository.createHabitWithInitialTarget(
                habit = Habit(
                    id = "demo-habit-stretch",
                    name = "Evening Stretching",
                    description = "Release neck and shoulder tension after desk sessions.",
                    trackingType = HabitTrackingType.BINARY,
                    frequency = HabitFrequency.DAILY,
                    unit = null,
                    createdAt = now,
                    updatedAt = now,
                ),
                initialTarget = HabitTargetHistory(
                    id = "demo-th-stretch-1",
                    habitId = "demo-habit-stretch",
                    targetValue = 1.0,
                    frequency = HabitFrequency.DAILY,
                    unit = null,
                    effectiveFrom = readingEffectiveInitial,
                    createdAt = now,
                ),
            )
        }
        habitRepository.recordHabitLog("demo-habit-stretch", today, 1.0, nowMillis = now)

        // 6. P3 Goals & Milestones
        p3GrowthRepository.upsertGoal(
            Goal(
                id = "demo-goal-mvp",
                title = "Ship Personal OS MVP",
                description = "Offline-first Android planner with Fresh Soft Minimal UI across Light & Night themes.",
                lifeDomainId = careerDomainId,
                targetDate = DateTimeUtils.toIsoDate(todayLocal.plusDays(30)),
                status = GoalStatus.ACTIVE,
                createdAt = now,
                updatedAt = now,
            ),
        )
        listOf(
            Triple("demo-ms-1", "P1 Daily Schedule & Habits Core", true),
            Triple("demo-ms-2", "P2 Backup & Template Import", true),
            Triple("demo-ms-3", "P3 Life Direction & Growth", true),
            Triple("demo-ms-4", "Final Polish & Release Readiness", false),
        ).forEachIndexed { idx, (id, msTitle, done) ->
            p3GrowthRepository.upsertMilestone(
                Milestone(
                    id = id,
                    goalId = "demo-goal-mvp",
                    title = msTitle,
                    isCompleted = done,
                    completedAt = if (done) now else null,
                    sortOrder = idx,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        p3GrowthRepository.upsertGoal(
            Goal(
                id = "demo-goal-wellbeing",
                title = "Sustainable Energy & Mindful Routine",
                description = "Maintain daily hydration, walking, and steady reading without burnout.",
                lifeDomainId = wellbeingDomainId,
                targetDate = DateTimeUtils.toIsoDate(todayLocal.plusDays(45)),
                status = GoalStatus.ACTIVE,
                createdAt = now,
                updatedAt = now,
            ),
        )
        listOf(
            Triple("demo-ms-w1", "Protect 30-min outdoor walk rhythm", true),
            Triple("demo-ms-w2", "Establish calm evening shutdown cue", false),
        ).forEachIndexed { idx, (id, msTitle, done) ->
            p3GrowthRepository.upsertMilestone(
                Milestone(
                    id = id,
                    goalId = "demo-goal-wellbeing",
                    title = msTitle,
                    isCompleted = done,
                    completedAt = if (done) now else null,
                    sortOrder = idx,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        }

        // 7. Journal Entries
        p3GrowthRepository.upsertJournalEntry(
            JournalEntry(
                id = "demo-journal-1",
                date = today,
                title = "Morning Clarity Notes",
                content = "Protected two hours of quiet deep work before checking messages. Progress feels steady and sustainable without chasing streaks.",
                moodTag = "Calm",
                lifeDomainId = wellbeingDomainId,
                goalId = "demo-goal-wellbeing",
                createdAt = now,
                updatedAt = now,
            ),
        )
        p3GrowthRepository.upsertJournalEntry(
            JournalEntry(
                id = "demo-journal-2",
                date = yesterday,
                title = "Architecture & Design Alignment",
                content = "Fresh Soft Minimal palette brings warmth and clear hierarchy across both Light and Night modes.",
                moodTag = "Focused",
                lifeDomainId = careerDomainId,
                goalId = "demo-goal-mvp",
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 8. Structured Reflections
        p3GrowthRepository.upsertReflectionEntry(
            ReflectionEntry(
                id = "demo-reflection-1",
                date = today,
                templateType = ReflectionTemplateType.WEEKLY_REVIEW,
                title = "Week 46 Check-in",
                promptsSummary = ReflectionTemplateType.WEEKLY_REVIEW.defaultPrompt,
                responseContent = "Steady focus rhythm maintained without rigid streak pressure. TimeBlocks protected deep work while keeping afternoons flexible.",
                lifeDomainId = careerDomainId,
                goalId = "demo-goal-mvp",
                createdAt = now,
                updatedAt = now,
            ),
        )
        p3GrowthRepository.upsertReflectionEntry(
            ReflectionEntry(
                id = "demo-reflection-2",
                date = yesterday,
                templateType = ReflectionTemplateType.DAILY_REFLECTION,
                title = "Midday Energy Check",
                promptsSummary = ReflectionTemplateType.DAILY_REFLECTION.defaultPrompt,
                responseContent = "Taking a 30-minute walk after lunch reset attention for the afternoon UI session.",
                lifeDomainId = wellbeingDomainId,
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 9. Learning Items
        p3GrowthRepository.upsertLearningItem(
            LearningItem(
                id = "demo-learning-1",
                topic = "Jetpack Compose Semantics",
                resourceReference = "Android Developers · Testing Cheat Sheet",
                notes = "Practiced Role.Tab semantics, scroll-to-node testing, and accessible component design.",
                status = LearningStatus.IN_PROGRESS,
                progressPercent = 75,
                lifeDomainId = knowledgeDomainId,
                goalId = "demo-goal-mvp",
                createdAt = now,
                updatedAt = now,
            ),
        )
        p3GrowthRepository.upsertLearningItem(
            LearningItem(
                id = "demo-learning-2",
                topic = "Room Database Migrations & Foreign Keys",
                resourceReference = "Official Room Documentation",
                notes = "Verified incremental schema v1 to v6 migrations and ON DELETE SET NULL preservation.",
                status = LearningStatus.COMPLETED,
                progressPercent = 100,
                lifeDomainId = careerDomainId,
                goalId = "demo-goal-mvp",
                createdAt = now,
                updatedAt = now,
            ),
        )

        // 10. Skills & Competencies
        p3GrowthRepository.upsertSkill(
            SkillCompetency(
                id = "demo-skill-1",
                name = "Architecture Design",
                level = SkillProficiencyLevel.PROFICIENT,
                practiceNotes = "Clean MVVM + Room v6 migration boundaries across P1–P3.",
                lifeDomainId = knowledgeDomainId,
                goalId = "demo-goal-mvp",
                createdAt = now,
                updatedAt = now,
            ),
        )
        p3GrowthRepository.upsertSkill(
            SkillCompetency(
                id = "demo-skill-2",
                name = "Visual Design Systems",
                level = SkillProficiencyLevel.COMPETENT,
                practiceNotes = "Fresh Soft Minimal token hierarchy, WCAG contrast, and dual-theme parity.",
                lifeDomainId = lifestyleDomainId,
                createdAt = now,
                updatedAt = now,
            ),
        )
        p3GrowthRepository.upsertSkill(
            SkillCompetency(
                id = "demo-skill-3",
                name = "Kotlin Coroutines & Flow",
                level = SkillProficiencyLevel.ADVANCED,
                practiceNotes = "Reactive StateFlow combination and offline-first transactional repositories.",
                lifeDomainId = careerDomainId,
                createdAt = now,
                updatedAt = now,
            ),
        )

        appMetadataDao.upsert(
            AppMetadataEntity(
                key = KEY_DEMO_SEEDED,
                value = "true",
                updatedAt = now,
            ),
        )
    }

    private fun toEpochMillis(
        isoDate: String,
        hour: Int,
        minute: Int,
        zoneId: String,
    ): Long = LocalDate.parse(isoDate)
        .atTime(LocalTime.of(hour, minute))
        .atZone(ZoneId.of(zoneId))
        .toInstant()
        .toEpochMilli()

    companion object {
        const val KEY_DEMO_SEEDED = "demo_sample_seeded"
    }
}
