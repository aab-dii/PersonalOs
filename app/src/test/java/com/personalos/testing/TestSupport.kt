package com.personalos.testing

import com.personalos.core.common.DateTimeUtils
import com.personalos.core.common.IdGenerator
import com.personalos.core.common.TimeProvider
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.Event
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TaskWithTimeBlocks
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockSeries
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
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
import com.personalos.domain.repository.ActualActivityRepository
import com.personalos.domain.repository.EventRepository
import com.personalos.domain.repository.HabitRepository
import com.personalos.domain.repository.P3GrowthRepository
import com.personalos.domain.repository.TaskRepository
import com.personalos.domain.repository.TimeBlockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeTimeProvider(
    var currentMillis: Long = 1_794_900_000_000L,
    var today: String = "2026-11-17",
    var zone: String = "Asia/Makassar",
) : TimeProvider {
    override fun nowMillis(): Long = currentMillis
    override fun todayIsoDate(): String = today
    override fun currentZoneId(): String = zone
}

class FakeActualActivityRepository : ActualActivityRepository {
    val items = MutableStateFlow<List<ActualActivity>>(emptyList())

    override suspend fun upsert(activity: ActualActivity) {
        items.value = items.value.filterNot { it.id == activity.id } + activity
    }

    override suspend fun getById(id: String): ActualActivity? = items.value.find { it.id == id }

    override suspend fun getByTimeBlockId(timeBlockId: String): ActualActivity? =
        items.value.find { it.timeBlockId == timeBlockId }

    override fun observeByDate(date: String): Flow<List<ActualActivity>> =
        items.map { list -> list.filter { it.date == date } }

    override fun observeByDateRange(startDate: String, endDate: String): Flow<List<ActualActivity>> =
        items.map { list -> list.filter { it.date in startDate..endDate } }

    override suspend fun deleteById(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}

class FakeTimeBlockRepository(
    private val activityRepo: FakeActualActivityRepository,
) : TimeBlockRepository {
    val items = MutableStateFlow<List<TimeBlock>>(emptyList())
    val seriesItems = MutableStateFlow<List<TimeBlockSeries>>(emptyList())

    override suspend fun upsert(timeBlock: TimeBlock) {
        items.value = items.value.filterNot { it.id == timeBlock.id } + timeBlock
    }

    override suspend fun createSeries(blocks: List<TimeBlock>) {
        blocks.forEach { block ->
            val slot = block.seriesOccurrenceDate ?: block.date
            val duplicate = block.seriesId != null && items.value.any {
                it.seriesId == block.seriesId && (it.seriesOccurrenceDate ?: it.date) == slot
            }
            if (!duplicate) {
                upsert(block)
            }
        }
    }

    override suspend fun createRecurringSeries(
        series: TimeBlockSeries,
        initialBlocks: List<TimeBlock>,
    ) {
        seriesItems.value = seriesItems.value.filterNot { it.id == series.id } + series
        createSeries(initialBlocks)
    }

    override suspend fun getSeriesById(seriesId: String): TimeBlockSeries? =
        seriesItems.value.find { it.id == seriesId }

    override suspend fun ensureRollingSeriesGenerated(
        todayIso: String,
        requestedRangeEndIso: String?,
        nowMillis: Long,
    ): Int {
        val horizonDate = TimeBlockSeriesHelper.computeRollingHorizonDate(todayIso, requestedRangeEndIso)
        var inserted = 0
        for (series in seriesItems.value.filter { it.isActive }) {
            val existingSlots = items.value
                .filter { it.seriesId == series.id }
                .mapTo(HashSet()) { it.seriesOccurrenceDate ?: it.date }
            val candidates = TimeBlockSeriesHelper.expandRollingDates(series, todayIso, horizonDate)
            val missing = candidates.filter { it !in existingSlots }
            if (missing.isNotEmpty()) {
                val newBlocks = TimeBlockSeriesHelper.buildBlocksForDates(series, missing, nowMillis)
                createSeries(newBlocks)
                inserted += newBlocks.size
            }
        }
        return inserted
    }

    override suspend fun getBySeriesId(seriesId: String): List<TimeBlock> =
        items.value.filter { it.seriesId == seriesId }.sortedWith(compareBy({ it.date }, { it.startAt }))

    override suspend fun updateThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        replacementBlocks: List<TimeBlock>,
    ) {
        deleteThisAndUpcomingPlanned(seriesId, pivotDate)
        createSeries(replacementBlocks)
    }

    override suspend fun updateSeriesAndUpcomingPlanned(
        pivotBlock: TimeBlock,
        title: String,
        newPivotDate: String,
        startHm: String,
        endHm: String,
        taskId: String?,
        lifeDomainId: String?,
        note: String?,
        recurrence: RecurrencePattern,
        recurrenceDays: String?,
        nowMillis: Long,
    ): List<TimeBlock> {
        val seriesId = pivotBlock.seriesId ?: error("No seriesId")
        val pivotSlotDate = pivotBlock.seriesOccurrenceDate ?: pivotBlock.date
        items.value = items.value.filterNot {
            it.seriesId == seriesId &&
                it.status == TimeBlockStatus.PLANNED &&
                (it.seriesOccurrenceDate ?: it.date) >= pivotSlotDate
        }
        val existingSeries = getSeriesById(seriesId)
        val normalizedDays = if (recurrence == RecurrencePattern.CUSTOM_DAYS) {
            RecurrencePattern.normalizeRecurrenceDays(recurrenceDays)
        } else {
            null
        }
        val sameCycle = existingSeries != null &&
            existingSeries.recurrencePattern == recurrence &&
            existingSeries.recurrenceDays == normalizedDays &&
            newPivotDate == pivotSlotDate
        val anchor = if (sameCycle) existingSeries.anchorDate else newPivotDate
        val cleanupFrom = minOf(pivotSlotDate, newPivotDate)
        val remainingExclusions = existingSeries?.excludedDates?.filterTo(sortedSetOf()) { it < cleanupFrom }.orEmpty()
        val updatedSeries = TimeBlockSeries(
            id = seriesId,
            title = title.trim(),
            startTime = startHm.trim(),
            endTime = endHm.trim(),
            zoneId = pivotBlock.zoneId,
            recurrencePattern = recurrence,
            recurrenceDays = normalizedDays,
            anchorDate = anchor,
            endDate = null,
            isActive = recurrence != RecurrencePattern.NONE,
            excludedDates = remainingExclusions,
            taskId = taskId,
            lifeDomainId = lifeDomainId,
            note = note?.trim()?.ifBlank { null },
            createdAt = existingSeries?.createdAt ?: nowMillis,
            updatedAt = maxOf(nowMillis, existingSeries?.updatedAt ?: nowMillis),
        )
        if (existingSeries != null || recurrence != RecurrencePattern.NONE) {
            seriesItems.value = seriesItems.value.filterNot { it.id == seriesId } + updatedSeries
        }
        val existingSlots = getBySeriesId(seriesId).mapTo(HashSet()) { it.seriesOccurrenceDate ?: it.date }
        val candidates = if (recurrence == RecurrencePattern.NONE) {
            listOf(newPivotDate)
        } else {
            val horizon = TimeBlockSeriesHelper.computeRollingHorizonDate(newPivotDate)
            TimeBlockSeriesHelper.expandRollingDates(updatedSeries, newPivotDate, horizon)
        }.filter { it !in existingSlots }
        val blocks = TimeBlockSeriesHelper.buildBlocksForDates(updatedSeries, candidates, nowMillis)
        createSeries(blocks)
        return blocks
    }

    override suspend fun deleteThisAndUpcomingPlanned(
        seriesId: String,
        pivotDate: String,
        nowMillis: Long,
    ): Int {
        val before = items.value.size
        items.value = items.value.filterNot {
            it.seriesId == seriesId &&
                it.status == TimeBlockStatus.PLANNED &&
                (it.seriesOccurrenceDate ?: it.date) >= pivotDate
        }
        getSeriesById(seriesId)?.let { series ->
            val candidateEnd = DateTimeUtils.toIsoDate(DateTimeUtils.parseIsoDate(pivotDate).minusDays(1L))
            val updatedEnd = if (series.endDate != null && series.endDate < candidateEnd) series.endDate else candidateEnd
            seriesItems.value = seriesItems.value.filterNot { it.id == seriesId } + series.copy(
                endDate = updatedEnd,
                isActive = series.isActive && updatedEnd >= series.anchorDate,
                updatedAt = maxOf(nowMillis, series.updatedAt),
            )
        }
        return before - items.value.size
    }

    override suspend fun deleteAllPlannedInSeries(
        seriesId: String,
        nowMillis: Long,
    ): Int {
        val before = items.value.size
        items.value = items.value.filterNot {
            it.seriesId == seriesId && it.status == TimeBlockStatus.PLANNED
        }
        getSeriesById(seriesId)?.let { series ->
            seriesItems.value = seriesItems.value.filterNot { it.id == seriesId } + series.copy(
                isActive = false,
                updatedAt = maxOf(nowMillis, series.updatedAt),
            )
        }
        return before - items.value.size
    }

    override suspend fun getById(id: String): TimeBlock? = items.value.find { it.id == id }

    override fun observeById(id: String): Flow<TimeBlock?> =
        items.map { list -> list.find { it.id == id } }

    override fun observeByDate(date: String): Flow<List<TimeBlock>> =
        items.map { list -> list.filter { it.date == date } }

    override fun observeByDateRange(startDate: String, endDate: String): Flow<List<TimeBlock>> =
        items.map { list -> list.filter { it.date in startDate..endDate } }

    override fun observeByTaskId(taskId: String): Flow<List<TimeBlock>> =
        items.map { list -> list.filter { it.taskId == taskId } }

    override suspend fun updateStatus(
        id: String,
        targetStatus: TimeBlockStatus,
        nowMillis: Long,
    ): TimeBlock {
        if (targetStatus == TimeBlockStatus.COMPLETED) {
            completeTimeBlock(id, nowMillis)
            return getById(id)!!
        }
        val current = getById(id) ?: throw NoSuchElementException(id)
        val updated = when (targetStatus) {
            TimeBlockStatus.SKIPPED -> current.markSkipped(nowMillis)
            TimeBlockStatus.CANCELLED -> current.markCancelled(nowMillis)
            TimeBlockStatus.PLANNED -> current
            TimeBlockStatus.COMPLETED -> error("handled")
        }
        upsert(updated)
        return updated
    }

    override suspend fun completeTimeBlock(id: String, nowMillis: Long): ActualActivity {
        val current = getById(id) ?: throw NoSuchElementException(id)
        val completed = current.markCompleted(nowMillis)
        upsert(completed)
        activityRepo.getByTimeBlockId(id)?.let { return it }
        val activity = ActualActivity(
            id = "act-from-$id",
            name = completed.title,
            date = completed.date,
            durationMillis = completed.durationMillis,
            startAt = completed.startAt,
            endAt = completed.endAt,
            zoneId = completed.zoneId,
            note = completed.note,
            timeBlockId = completed.id,
            taskId = completed.taskId,
            lifeDomainId = completed.lifeDomainId,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        activityRepo.upsert(activity)
        return activity
    }

    override suspend fun reschedule(
        id: String,
        newDate: String,
        newStartAt: Long,
        newEndAt: Long,
        newZoneId: String,
        nowMillis: Long,
    ): TimeBlock {
        val current = getById(id) ?: throw NoSuchElementException(id)
        val updated = current.reschedule(newDate, newStartAt, newEndAt, newZoneId, nowMillis)
        upsert(updated)
        return updated
    }

    override suspend fun deleteById(
        id: String,
        nowMillis: Long,
    ) {
        val existing = items.value.find { it.id == id }
        items.value = items.value.filterNot { it.id == id }
        val seriesId = existing?.seriesId
        if (seriesId != null) {
            getSeriesById(seriesId)?.let { series ->
                val slotDate = existing.seriesOccurrenceDate ?: existing.date
                seriesItems.value = seriesItems.value.filterNot { it.id == seriesId } + series.copy(
                    excludedDates = series.excludedDates + slotDate,
                    updatedAt = maxOf(nowMillis, series.updatedAt),
                )
            }
        }
    }
}

class FakeEventRepository : EventRepository {
    val items = MutableStateFlow<List<Event>>(emptyList())

    override suspend fun upsert(event: Event) {
        items.value = items.value.filterNot { it.id == event.id } + event
    }

    override suspend fun getById(id: String): Event? = items.value.find { it.id == id }

    override fun observeByDate(date: String): Flow<List<Event>> =
        items.map { list -> list.filter { it.date == date } }

    override fun observeByDateRange(startDate: String, endDate: String): Flow<List<Event>> =
        items.map { list -> list.filter { it.date in startDate..endDate } }

    override suspend fun cancel(id: String, nowMillis: Long): Event {
        val current = getById(id) ?: throw NoSuchElementException(id)
        val updated = current.cancel(nowMillis)
        upsert(updated)
        return updated
    }

    override suspend fun deleteById(id: String) {
        items.value = items.value.filterNot { it.id == id }
    }
}

class FakeHabitRepository : HabitRepository {
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val targets = MutableStateFlow<List<HabitTargetHistory>>(emptyList())
    val logs = MutableStateFlow<List<HabitLog>>(emptyList())

    override suspend fun createHabitWithInitialTarget(
        habit: Habit,
        initialTarget: HabitTargetHistory,
    ) {
        upsertHabit(habit)
        targets.value = targets.value + initialTarget
    }

    override suspend fun upsertHabit(habit: Habit) {
        habits.value = habits.value.filterNot { it.id == habit.id } + habit
    }

    override suspend fun getById(id: String): Habit? = habits.value.find { it.id == id }

    override fun observeActiveHabits(): Flow<List<Habit>> =
        habits.map { list -> list.filter { !it.isArchived } }

    override fun observeAllHabits(): Flow<List<Habit>> = habits

    override fun observeTargetHistory(habitId: String): Flow<List<HabitTargetHistory>> =
        targets.map { list -> list.filter { it.habitId == habitId } }

    override suspend fun updateHabitTarget(
        habitId: String,
        newTargetValue: Double,
        frequency: HabitFrequency,
        unit: String?,
        effectiveFrom: String,
        nowMillis: Long,
    ): HabitTargetHistory {
        val snapshot = HabitTargetHistory(
            id = "th-${targets.value.size + 1}",
            habitId = habitId,
            targetValue = newTargetValue,
            frequency = frequency,
            unit = unit,
            effectiveFrom = effectiveFrom,
            createdAt = nowMillis,
        )
        targets.value = targets.value + snapshot
        return snapshot
    }

    override suspend fun recordHabitLog(
        habitId: String,
        date: String,
        recordedValue: Double,
        note: String?,
        nowMillis: Long,
    ): HabitLog {
        val history = targets.value.filter { it.habitId == habitId }
        val target = HabitTargetHistory.resolveEffectiveTarget(history, date)!!
        val existing = getLogForDate(habitId, date)
        val log = HabitLog(
            id = existing?.id ?: "hl-${logs.value.size + 1}",
            habitId = habitId,
            targetHistoryId = existing?.targetHistoryId ?: target.id,
            date = date,
            recordedValue = recordedValue,
            isCompleted = recordedValue >= target.targetValue,
            note = note,
            createdAt = existing?.createdAt ?: nowMillis,
            updatedAt = nowMillis,
        )
        logs.value = logs.value.filterNot { it.id == log.id } + log
        return log
    }

    override suspend fun getLogForDate(habitId: String, date: String): HabitLog? =
        logs.value.find { it.habitId == habitId && it.date == date }

    override fun observeLogsByDate(date: String): Flow<List<HabitLog>> =
        logs.map { list -> list.filter { it.date == date } }

    override fun observeLogsForHabitInRange(
        habitId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<HabitLog>> = logs.map { list ->
        list.filter { it.habitId == habitId && it.date in startDate..endDate }
    }

    override suspend fun archiveHabit(habitId: String, nowMillis: Long): Habit {
        val current = getById(habitId) ?: throw NoSuchElementException(habitId)
        val archived = current.archive(nowMillis)
        upsertHabit(archived)
        return archived
    }
}

class FakeTaskRepository(
    private val timeBlockRepo: FakeTimeBlockRepository,
) : TaskRepository {
    val tasks = MutableStateFlow<List<Task>>(emptyList())

    override suspend fun upsert(task: Task) {
        tasks.value = tasks.value.filterNot { it.id == task.id } + task
    }

    override suspend fun getById(id: String): Task? = tasks.value.find { it.id == id }

    override fun observeActiveTasks(): Flow<List<Task>> =
        tasks.map { list -> list.filter { !it.isArchived } }

    override fun observeAllTasks(): Flow<List<Task>> = tasks

    override fun observeTaskWithTimeBlocks(taskId: String): Flow<TaskWithTimeBlocks?> =
        combine(tasks, timeBlockRepo.items) { taskList, blocks ->
            taskList.find { it.id == taskId }?.let { task ->
                TaskWithTimeBlocks(task, blocks.filter { it.taskId == taskId })
            }
        }

    override fun observeActiveTasksWithTimeBlocks(): Flow<List<TaskWithTimeBlocks>> =
        combine(observeActiveTasks(), timeBlockRepo.items) { taskList, blocks ->
            taskList.map { task ->
                TaskWithTimeBlocks(task, blocks.filter { it.taskId == task.id })
            }
        }

    override suspend fun updateStatus(id: String, targetStatus: TaskStatus, nowMillis: Long): Task {
        val current = getById(id) ?: throw NoSuchElementException(id)
        val updated = current.updateStatus(targetStatus, nowMillis)
        upsert(updated)
        if (current.status != TaskStatus.COMPLETED &&
            targetStatus == TaskStatus.COMPLETED &&
            current.recurrencePattern != RecurrencePattern.NONE
        ) {
            val todayIso = DateTimeUtils.toIsoDate(nowMillis, java.time.ZoneId.systemDefault())
            current.nextRecurringInstance(
                newId = IdGenerator.newId(),
                fallbackBaseIsoDate = todayIso,
                nowMillis = nowMillis,
            )?.let { nextTask ->
                upsert(nextTask)
            }
        }
        return updated
    }

    override suspend fun archiveTask(id: String, nowMillis: Long): Task {
        val current = getById(id) ?: throw NoSuchElementException(id)
        val archived = current.archive(nowMillis)
        upsert(archived)
        return archived
    }

    override suspend fun scheduleTimeBlockForTask(
        taskId: String,
        timeBlock: TimeBlock,
        inheritLifeDomainIfUnspecified: Boolean,
    ): TimeBlock {
        val task = getById(taskId)
        val resolved = if (inheritLifeDomainIfUnspecified && timeBlock.lifeDomainId == null && task != null) {
            timeBlock.copy(lifeDomainId = task.lifeDomainId)
        } else {
            timeBlock
        }
        timeBlockRepo.upsert(resolved)
        return resolved
    }
}

class FakeP3GrowthRepository : P3GrowthRepository {
    val vision = MutableStateFlow("")
    val values = MutableStateFlow<List<PersonalValue>>(emptyList())
    val domains = MutableStateFlow<List<LifeDomain>>(emptyList())
    val goals = MutableStateFlow<List<Goal>>(emptyList())
    val milestones = MutableStateFlow<List<Milestone>>(emptyList())
    val journals = MutableStateFlow<List<JournalEntry>>(emptyList())
    val reflections = MutableStateFlow<List<ReflectionEntry>>(emptyList())
    val learningItems = MutableStateFlow<List<LearningItem>>(emptyList())
    val skills = MutableStateFlow<List<SkillCompetency>>(emptyList())

    override fun observeLifeVision(): Flow<String> = vision

    override suspend fun saveLifeVision(statement: String, nowMillis: Long) {
        vision.value = statement.trim()
    }

    override fun observeActivePersonalValues(): Flow<List<PersonalValue>> =
        values.map { list -> list.filter { !it.isArchived } }

    override suspend fun upsertPersonalValue(value: PersonalValue) {
        values.value = values.value.filterNot { it.id == value.id } + value
    }

    override suspend fun archivePersonalValue(id: String, nowMillis: Long) {
        values.value = values.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }

    override fun observeActiveLifeDomains(): Flow<List<LifeDomain>> =
        domains.map { list -> list.filter { !it.isArchived } }

    override fun observeAllLifeDomains(): Flow<List<LifeDomain>> = domains

    override suspend fun upsertLifeDomain(domain: LifeDomain) {
        domains.value = domains.value.filterNot { it.id == domain.id } + domain
    }

    override suspend fun seedSuggestedLifeDomains(nowMillis: Long): Int {
        val existingNames = domains.value.map { it.name.trim().lowercase() }.toMutableSet()
        var added = 0
        SuggestedLifeDomains.NAMES.forEachIndexed { idx, name ->
            if (name.lowercase() !in existingNames) {
                upsertLifeDomain(
                    LifeDomain(
                        id = "seed-dom-$idx",
                        name = name,
                        sortOrder = idx,
                        createdAt = nowMillis,
                        updatedAt = nowMillis,
                    ),
                )
                existingNames += name.lowercase()
                added++
            }
        }
        return added
    }

    override suspend fun archiveLifeDomain(id: String, nowMillis: Long) {
        domains.value = domains.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }

    override fun observeActiveGoalsWithMilestones(): Flow<List<GoalWithMilestones>> =
        combine(goals, milestones) { gList, mList ->
            gList.filter { !it.isArchived }.map { goal ->
                GoalWithMilestones(goal, mList.filter { it.goalId == goal.id })
            }
        }

    override suspend fun upsertGoal(goal: Goal) {
        goals.value = goals.value.filterNot { it.id == goal.id } + goal
    }

    override suspend fun updateGoalStatus(goalId: String, status: GoalStatus, nowMillis: Long) {
        goals.value = goals.value.map {
            if (it.id == goalId) it.copy(status = status, updatedAt = nowMillis) else it
        }
    }

    override suspend fun archiveGoal(goalId: String, nowMillis: Long) {
        goals.value = goals.value.map { if (it.id == goalId) it.archive(nowMillis) else it }
    }

    override suspend fun upsertMilestone(milestone: Milestone) {
        milestones.value = milestones.value.filterNot { it.id == milestone.id } + milestone
    }

    override suspend fun toggleMilestoneCompleted(milestoneId: String, nowMillis: Long) {
        milestones.value = milestones.value.map { ms ->
            if (ms.id == milestoneId) {
                val done = !ms.isCompleted
                ms.copy(isCompleted = done, completedAt = if (done) nowMillis else null, updatedAt = nowMillis)
            } else {
                ms
            }
        }
    }

    override fun observeActiveJournalEntries(): Flow<List<JournalEntry>> =
        journals.map { list -> list.filter { !it.isArchived } }

    override suspend fun upsertJournalEntry(entry: JournalEntry) {
        journals.value = journals.value.filterNot { it.id == entry.id } + entry
    }

    override suspend fun archiveJournalEntry(id: String, nowMillis: Long) {
        journals.value = journals.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }

    override fun observeActiveReflections(): Flow<List<ReflectionEntry>> =
        reflections.map { list -> list.filter { !it.isArchived } }

    override suspend fun upsertReflectionEntry(entry: ReflectionEntry) {
        reflections.value = reflections.value.filterNot { it.id == entry.id } + entry
    }

    override suspend fun archiveReflectionEntry(id: String, nowMillis: Long) {
        reflections.value = reflections.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }

    override fun observeActiveLearningItems(): Flow<List<LearningItem>> =
        learningItems.map { list -> list.filter { !it.isArchived } }

    override suspend fun upsertLearningItem(item: LearningItem) {
        learningItems.value = learningItems.value.filterNot { it.id == item.id } + item
    }

    override suspend fun updateLearningProgress(
        itemId: String,
        status: LearningStatus,
        progressPercent: Int,
        nowMillis: Long,
    ) {
        learningItems.value = learningItems.value.map { item ->
            if (item.id == itemId) {
                item.copy(status = status, progressPercent = progressPercent.coerceIn(0, 100), updatedAt = nowMillis)
            } else {
                item
            }
        }
    }

    override suspend fun archiveLearningItem(id: String, nowMillis: Long) {
        learningItems.value = learningItems.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }

    override fun observeActiveSkills(): Flow<List<SkillCompetency>> =
        skills.map { list -> list.filter { !it.isArchived } }

    override suspend fun upsertSkill(skill: SkillCompetency) {
        skills.value = skills.value.filterNot { it.id == skill.id } + skill
    }

    override suspend fun updateSkillLevel(skillId: String, level: SkillProficiencyLevel, nowMillis: Long) {
        skills.value = skills.value.map { if (it.id == skillId) it.copy(level = level, updatedAt = nowMillis) else it }
    }

    override suspend fun archiveSkill(id: String, nowMillis: Long) {
        skills.value = skills.value.map { if (it.id == id) it.archive(nowMillis) else it }
    }
}
