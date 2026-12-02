package com.personalos.ui.growth

import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.growth.GoalStatus
import com.personalos.domain.model.growth.LearningStatus
import com.personalos.domain.model.growth.ReflectionTemplateType
import com.personalos.domain.model.growth.SkillProficiencyLevel
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeHabitRepository
import com.personalos.testing.FakeP3GrowthRepository
import com.personalos.testing.FakeTaskRepository
import com.personalos.testing.FakeTimeBlockRepository
import com.personalos.testing.FakeTimeProvider
import com.personalos.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GrowthViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var habitRepo: FakeHabitRepository
    private lateinit var taskRepo: FakeTaskRepository
    private lateinit var p3Repo: FakeP3GrowthRepository
    private lateinit var viewModel: GrowthViewModel

    @Before
    fun setUp() {
        val activityRepo = FakeActualActivityRepository()
        val timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        habitRepo = FakeHabitRepository()
        taskRepo = FakeTaskRepository(timeBlockRepo)
        p3Repo = FakeP3GrowthRepository()
        viewModel = GrowthViewModel(
            habitRepository = habitRepo,
            taskRepository = taskRepo,
            p3GrowthRepository = p3Repo,
            timeBlockRepository = timeBlockRepo,
            actualActivityRepository = activityRepo,
            timeProvider = FakeTimeProvider(),
        )
    }

    @Test
    fun habitsAndTasks_createLogAndScheduleTimeBlocksCleanly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.createHabit(
            name = "Hydration",
            trackingType = HabitTrackingType.QUANTITY,
            frequency = HabitFrequency.DAILY,
            targetValue = 8.0,
            unit = "glasses",
        )
        assertEquals(1, viewModel.uiState.value.habits.size)
        val habitId = viewModel.uiState.value.habits.first().habit.id

        viewModel.recordHabitProgress(habitId, 8.0)
        assertTrue(viewModel.uiState.value.habits.first().todayLog?.isCompleted == true)

        viewModel.selectSection(GrowthSection.TASKS)
        assertEquals(GrowthSection.TASKS, viewModel.uiState.value.selectedSection)

        viewModel.createTask(title = "Prepare slides", priority = TaskPriority.HIGH)
        assertEquals(1, viewModel.uiState.value.tasks.size)
        val taskId = viewModel.uiState.value.tasks.first().task.id

        viewModel.scheduleTimeBlockForTask(
            taskId = taskId,
            blockTitle = "Slide outline",
            date = "2026-11-17",
            startAt = 10_000L,
            endAt = 20_000L,
        )
        assertEquals(1, viewModel.uiState.value.tasks.first().timeBlocks.size)

        viewModel.updateTaskStatus(taskId, TaskStatus.COMPLETED)
        assertEquals(TaskStatus.COMPLETED, viewModel.uiState.value.tasks.first().task.status)

        collector.cancel()
    }

    @Test
    fun goalsJournalReflectionLearningAndSkills_manageLifecycleCleanly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectSection(GrowthSection.GOALS)
        viewModel.createGoal(title = "Finish Kotlin Multiplatform study")
        val goalId = viewModel.uiState.value.goals.first().goal.id
        viewModel.addMilestone(goalId, "Complete Coroutines module")
        val milestoneId = viewModel.uiState.value.goals.first().milestones.first().id
        viewModel.toggleMilestone(milestoneId)
        assertTrue(viewModel.uiState.value.goals.first().milestones.first().isCompleted)
        viewModel.updateGoalStatus(goalId, GoalStatus.COMPLETED)
        assertEquals(GoalStatus.COMPLETED, viewModel.uiState.value.goals.first().goal.status)

        viewModel.createJournalEntry(title = "Calm Focus", content = "Protected morning block.")
        assertEquals(1, viewModel.uiState.value.journalEntries.size)

        viewModel.createReflection(
            templateType = ReflectionTemplateType.WEEKLY_REVIEW,
            title = "Week 46 Check-in",
            responseContent = "Sustainable rhythm maintained.",
        )
        assertEquals(1, viewModel.uiState.value.reflections.size)

        viewModel.createLearningItem(topic = "Jetpack Compose Semantics")
        val learningId = viewModel.uiState.value.learningItems.first().id
        viewModel.updateLearningProgress(learningId, LearningStatus.IN_PROGRESS, 75)
        assertEquals(75, viewModel.uiState.value.learningItems.first().progressPercent)

        viewModel.createSkill(name = "Architecture Design", level = SkillProficiencyLevel.COMPETENT)
        val skillId = viewModel.uiState.value.skills.first().id
        viewModel.updateSkillLevel(skillId, SkillProficiencyLevel.PROFICIENT)
        assertEquals(SkillProficiencyLevel.PROFICIENT, viewModel.uiState.value.skills.first().level)

        collector.cancel()
    }

    @Test
    fun searchFiltersAndDetailEdits_updateAllEntitiesCleanly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Habit target history + recent logs exposed on HabitItemUi
        viewModel.createHabit(
            name = "Reading",
            trackingType = HabitTrackingType.DURATION,
            frequency = HabitFrequency.DAILY,
            targetValue = 30.0,
            unit = "min",
        )
        val habitId = viewModel.uiState.value.habits.first().habit.id
        viewModel.recordHabitProgress(habitId, 30.0)
        assertEquals(1, viewModel.uiState.value.habits.first().targetHistory.size)
        assertEquals(1, viewModel.uiState.value.habits.first().recentLogs.size)

        // Task search/filter & full Task edit
        viewModel.createTask(title = "Ship UI", priority = TaskPriority.HIGH)
        val task = viewModel.uiState.value.tasks.first().task
        viewModel.updateTask(task.copy(title = "Ship Fresh UI", description = "100% FigCraft parity"))
        assertEquals("Ship Fresh UI", viewModel.uiState.value.tasks.first().task.title)

        viewModel.setSearchQuery("Fresh")
        viewModel.setTaskFilter(TaskListFilter.HIGH_PRIORITY)
        assertEquals("Fresh", viewModel.uiState.value.searchQuery)
        assertEquals(TaskListFilter.HIGH_PRIORITY, viewModel.uiState.value.taskFilter)
        viewModel.clearSearchAndFilters()
        assertEquals("", viewModel.uiState.value.searchQuery)
        assertEquals(TaskListFilter.ALL, viewModel.uiState.value.taskFilter)

        // Goal edit, Journal edit, Learning edit, Skill edit
        viewModel.createGoal(title = "Initial Goal")
        val goal = viewModel.uiState.value.goals.first().goal
        viewModel.updateGoal(goal.copy(title = "Updated Goal"))
        assertEquals("Updated Goal", viewModel.uiState.value.goals.first().goal.title)

        viewModel.createJournalEntry(title = "Draft", content = "Notes")
        val journal = viewModel.uiState.value.journalEntries.first()
        viewModel.updateJournalEntry(journal.copy(title = "Edited Title", content = "Refined notes"))
        assertEquals("Edited Title", viewModel.uiState.value.journalEntries.first().title)

        viewModel.createLearningItem(topic = "Compose")
        val learning = viewModel.uiState.value.learningItems.first()
        viewModel.updateLearningItem(learning.copy(topic = "Compose Semantics", progressPercent = 80))
        assertEquals(80, viewModel.uiState.value.learningItems.first().progressPercent)

        viewModel.createSkill(name = "Design")
        val skill = viewModel.uiState.value.skills.first()
        viewModel.updateSkill(skill.copy(name = "Visual Design", level = SkillProficiencyLevel.ADVANCED))
        assertEquals(SkillProficiencyLevel.ADVANCED, viewModel.uiState.value.skills.first().level)

        collector.cancel()
    }
}
