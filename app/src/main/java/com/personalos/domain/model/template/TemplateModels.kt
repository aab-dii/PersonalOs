package com.personalos.domain.model.template

import com.personalos.core.common.DateTimeUtils
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TaskPriority
import java.time.LocalDate

const val TEMPLATE_FORMAT_ID = "personal_os_template"
const val CURRENT_TEMPLATE_FORMAT_VERSION = 1
const val LEGACY_TEMPLATE_FORMAT_VERSION = 0

enum class ImportConflictStrategy {
    SKIP_CONFLICTS,
    IMPORT_AS_NEW,
}

data class TemplateHabitDef(
    val id: String? = null,
    val name: String,
    val description: String? = null,
    val trackingType: HabitTrackingType,
    val frequency: HabitFrequency,
    val targetValue: Double,
    val unit: String? = null,
    val lifeDomainId: String? = null,
)

data class TemplateTaskDef(
    val id: String? = null,
    val title: String,
    val description: String? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val deadlineDate: String? = null,
    val dueDayOffset: Int? = null,
    val recurrence: RecurrencePattern = RecurrencePattern.NONE,
    val lifeDomainId: String? = null,
)

data class TemplateLifeDomainDef(
    val id: String? = null,
    val name: String,
    val mission: String? = null,
    val description: String? = null,
    val colorToken: String? = null,
    val sortOrder: Int = 0,
)

data class TemplateTimeBlockDef(
    val id: String? = null,
    val title: String,
    val startTime: String,
    val endTime: String,
    val dayOffset: Int = 0,
    val date: String? = null,
    val recurrence: RecurrencePattern = RecurrencePattern.NONE,
    val repeatCount: Int? = null,
    val daysOfWeek: List<String> = emptyList(),
    val taskId: String? = null,
    val habitId: String? = null,
    val lifeDomainId: String? = null,
    val category: String? = null,
    val note: String? = null,
) {
    fun expandTargetDates(todayLocal: LocalDate): List<String> {
        val baseDate = date ?: DateTimeUtils.toIsoDate(todayLocal.plusDays(dayOffset.toLong()))
        return if (daysOfWeek.isNotEmpty()) {
            RecurrencePattern.expandDaysOfWeek(baseDate, daysOfWeek, repeatCount)
        } else {
            recurrence.expandTimeBlockDates(baseDate, repeatCount)
        }
    }
}

data class TemplateGoalDef(
    val id: String? = null,
    val title: String,
    val description: String? = null,
    val lifeDomainId: String? = null,
    val targetDayOffset: Int? = null,
    val targetDate: String? = null,
    val milestones: List<String> = emptyList(),
)

data class TemplatePayload(
    val format: String = TEMPLATE_FORMAT_ID,
    val formatVersion: Int = CURRENT_TEMPLATE_FORMAT_VERSION,
    val templateName: String,
    val description: String? = null,
    val habits: List<TemplateHabitDef> = emptyList(),
    val tasks: List<TemplateTaskDef> = emptyList(),
    val lifeDomains: List<TemplateLifeDomainDef> = emptyList(),
    val timeBlocks: List<TemplateTimeBlockDef> = emptyList(),
    val goals: List<TemplateGoalDef> = emptyList(),
)

data class ImportConflictItem(
    val entityType: String,
    val identifier: String,
    val reason: String,
)

data class TemplateImportPreview(
    val templateName: String,
    val proposedHabitsCount: Int,
    val proposedTasksCount: Int,
    val proposedLifeDomainsCount: Int = 0,
    val proposedTimeBlocksCount: Int = 0,
    val proposedGoalsCount: Int = 0,
    val proposedMilestonesCount: Int = 0,
    val conflicts: List<ImportConflictItem>,
    val warnings: List<String>,
    val payload: TemplatePayload,
)

sealed interface TemplateValidationResult {
    data class Valid(
        val payload: TemplatePayload,
        val warnings: List<String>,
    ) : TemplateValidationResult

    data class Invalid(
        val errors: List<String>,
    ) : TemplateValidationResult
}

data class TemplateImportExecutionResult(
    val importedHabitsCount: Int,
    val importedTasksCount: Int,
    val importedLifeDomainsCount: Int = 0,
    val importedTimeBlocksCount: Int = 0,
    val importedGoalsCount: Int = 0,
    val importedMilestonesCount: Int = 0,
    val skippedConflictsCount: Int,
    val warnings: List<String>,
)

object StarterTemplates {
    val deepWorkMakerDay = TemplatePayload(
        templateName = "Deep Work & Maker Day",
        description = "Morning deep work blocks, focus habits, prioritized tasks, and a shipping goal.",
        lifeDomains = listOf(
            TemplateLifeDomainDef(
                id = "tpl-dw-dom-work",
                name = "Career & Professional",
                mission = null,
                description = null,
                sortOrder = 0,
            ),
        ),
        habits = listOf(
            TemplateHabitDef(
                id = "tpl-dw-hab-focus",
                name = "Focused Maker Session",
                description = "Uninterrupted deep focus without context switching",
                trackingType = HabitTrackingType.DURATION,
                frequency = HabitFrequency.DAILY,
                targetValue = 90.0,
                unit = "min",
            ),
            TemplateHabitDef(
                id = "tpl-dw-hab-shutdown",
                name = "Digital Shutdown Ritual",
                description = "Close open loops before leaving workspace",
                trackingType = HabitTrackingType.BINARY,
                frequency = HabitFrequency.DAILY,
                targetValue = 1.0,
            ),
        ),
        tasks = listOf(
            TemplateTaskDef(
                id = "tpl-dw-task-spec",
                title = "Draft Core Feature Architecture",
                description = "Outline data flow, edge cases, and verification plan",
                priority = TaskPriority.HIGH,
                dueDayOffset = 1,
            ),
            TemplateTaskDef(
                id = "tpl-dw-task-inbox",
                title = "Clear Async Inbox & Reviews",
                description = "Batch communication outside maker hours",
                priority = TaskPriority.MEDIUM,
                dueDayOffset = 0,
            ),
        ),
        goals = listOf(
            TemplateGoalDef(
                id = "tpl-dw-goal-ship",
                title = "Ship Core Milestone Calmly",
                description = "Deliver meaningful work through steady daily blocks",
                lifeDomainId = "tpl-dw-dom-work",
                targetDayOffset = 14,
                milestones = listOf(
                    "Define scope and acceptance criteria",
                    "Complete core implementation",
                    "Verify quality and write final notes",
                ),
            ),
        ),
        timeBlocks = listOf(
            TemplateTimeBlockDef(
                id = "tpl-dw-tb-1",
                title = "Deep Work: Core Feature",
                startTime = "09:00",
                endTime = "10:30",
                dayOffset = 0,
                taskId = "tpl-dw-task-spec",
                habitId = "tpl-dw-hab-focus",
                category = "Focus",
                note = "Phone silent · single priority task",
            ),
            TemplateTimeBlockDef(
                id = "tpl-dw-tb-2",
                title = "Architecture & Code Review",
                startTime = "13:30",
                endTime = "14:30",
                dayOffset = 0,
                taskId = "tpl-dw-task-spec",
                category = "Maker",
            ),
            TemplateTimeBlockDef(
                id = "tpl-dw-tb-3",
                title = "Inbox Zero & Workday Shutdown",
                startTime = "16:30",
                endTime = "17:00",
                dayOffset = 0,
                taskId = "tpl-dw-task-inbox",
                habitId = "tpl-dw-hab-shutdown",
                category = "Wrap-up",
            ),
        ),
    )

    val balancedHealthRhythm = TemplatePayload(
        templateName = "Balanced Health & Mindful Rhythm",
        description = "Movement, hydration, wind-down habits, restorative time blocks, and energy goal.",
        lifeDomains = listOf(
            TemplateLifeDomainDef(
                id = "tpl-hm-dom-health",
                name = "Physical & Mental Wellbeing",
                mission = null,
                description = null,
                sortOrder = 3,
            ),
        ),
        habits = listOf(
            TemplateHabitDef(
                id = "tpl-hm-hab-walk",
                name = "Morning Walk & Sunlight",
                trackingType = HabitTrackingType.DURATION,
                frequency = HabitFrequency.DAILY,
                targetValue = 20.0,
                unit = "min",
            ),
            TemplateHabitDef(
                id = "tpl-hm-hab-water",
                name = "Daily Hydration",
                trackingType = HabitTrackingType.QUANTITY,
                frequency = HabitFrequency.DAILY,
                targetValue = 8.0,
                unit = "glasses",
            ),
            TemplateHabitDef(
                id = "tpl-hm-hab-stretch",
                name = "Evening Mobility & Stretch",
                trackingType = HabitTrackingType.BINARY,
                frequency = HabitFrequency.DAILY,
                targetValue = 1.0,
            ),
        ),
        tasks = listOf(
            TemplateTaskDef(
                id = "tpl-hm-task-meals",
                title = "Plan Nourishing Meals for the Week",
                priority = TaskPriority.MEDIUM,
                dueDayOffset = 1,
            ),
            TemplateTaskDef(
                id = "tpl-hm-task-sunset",
                title = "Prepare Screen-Free Wind-Down Corner",
                priority = TaskPriority.LOW,
                dueDayOffset = 0,
            ),
        ),
        goals = listOf(
            TemplateGoalDef(
                id = "tpl-hm-goal-energy",
                title = "Build Sustainable Daily Energy",
                description = "Anchor mornings and evenings without streak pressure",
                lifeDomainId = "tpl-hm-dom-health",
                targetDayOffset = 21,
                milestones = listOf(
                    "Establish consistent morning walk cadence",
                    "Keep midday screen breaks effortless",
                    "Protect calm evening wind-down routine",
                ),
            ),
        ),
        timeBlocks = listOf(
            TemplateTimeBlockDef(
                id = "tpl-hm-tb-1",
                title = "Morning Walk & Sunlight",
                startTime = "07:00",
                endTime = "07:30",
                dayOffset = 0,
                habitId = "tpl-hm-hab-walk",
                category = "Wellbeing",
            ),
            TemplateTimeBlockDef(
                id = "tpl-hm-tb-2",
                title = "Mindful Lunch & Midday Reset",
                startTime = "12:30",
                endTime = "13:15",
                dayOffset = 0,
                category = "Rest",
                note = "Step away from screens",
            ),
            TemplateTimeBlockDef(
                id = "tpl-hm-tb-3",
                title = "Evening Wind-Down & Stretch",
                startTime = "20:30",
                endTime = "21:00",
                dayOffset = 0,
                taskId = "tpl-hm-task-sunset",
                habitId = "tpl-hm-hab-stretch",
                category = "Wellbeing",
            ),
        ),
    )

    val learningMasterySprint = TemplatePayload(
        templateName = "Learning & Skill Mastery Sprint",
        description = "Study blocks, deliberate practice habits, learning tasks, and mastery milestones.",
        lifeDomains = listOf(
            TemplateLifeDomainDef(
                id = "tpl-ls-dom-learn",
                name = "Knowledge & Intellectual Growth",
                mission = null,
                description = null,
                sortOrder = 1,
            ),
        ),
        habits = listOf(
            TemplateHabitDef(
                id = "tpl-ls-hab-practice",
                name = "Deliberate Skill Practice",
                trackingType = HabitTrackingType.DURATION,
                frequency = HabitFrequency.DAILY,
                targetValue = 45.0,
                unit = "min",
            ),
            TemplateHabitDef(
                id = "tpl-ls-hab-notes",
                name = "Summarize Key Insights",
                trackingType = HabitTrackingType.BINARY,
                frequency = HabitFrequency.DAILY,
                targetValue = 1.0,
            ),
        ),
        tasks = listOf(
            TemplateTaskDef(
                id = "tpl-ls-task-read",
                title = "Read Core Material & Highlight Notes",
                priority = TaskPriority.HIGH,
                dueDayOffset = 2,
            ),
            TemplateTaskDef(
                id = "tpl-ls-task-build",
                title = "Build Mini Hands-On Exercise",
                priority = TaskPriority.MEDIUM,
                dueDayOffset = 3,
            ),
        ),
        goals = listOf(
            TemplateGoalDef(
                id = "tpl-ls-goal-master",
                title = "Master Core Topic Fundamentals",
                description = "Turn passive reading into reusable personal notes and projects",
                lifeDomainId = "tpl-ls-dom-learn",
                targetDayOffset = 30,
                milestones = listOf(
                    "Finish foundational chapters & notes",
                    "Complete 3 hands-on practice exercises",
                    "Synthesize personal reference summary",
                ),
            ),
        ),
        timeBlocks = listOf(
            TemplateTimeBlockDef(
                id = "tpl-ls-tb-1",
                title = "Focused Study Session",
                startTime = "10:00",
                endTime = "11:00",
                dayOffset = 0,
                taskId = "tpl-ls-task-read",
                habitId = "tpl-ls-hab-notes",
                category = "Learning",
            ),
            TemplateTimeBlockDef(
                id = "tpl-ls-tb-2",
                title = "Hands-On Practice & Recall",
                startTime = "19:00",
                endTime = "19:45",
                dayOffset = 0,
                taskId = "tpl-ls-task-build",
                habitId = "tpl-ls-hab-practice",
                category = "Practice",
            ),
        ),
    )

    val all: List<TemplatePayload> = listOf(
        deepWorkMakerDay,
        balancedHealthRhythm,
        learningMasterySprint,
    )
}
