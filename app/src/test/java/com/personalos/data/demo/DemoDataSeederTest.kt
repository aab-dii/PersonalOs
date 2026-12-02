package com.personalos.data.demo

import com.personalos.data.local.dao.AppMetadataDao
import com.personalos.data.local.entity.AppMetadataEntity
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import com.personalos.testing.FakeActualActivityRepository
import com.personalos.testing.FakeEventRepository
import com.personalos.testing.FakeHabitRepository
import com.personalos.testing.FakeP3GrowthRepository
import com.personalos.testing.FakeTaskRepository
import com.personalos.testing.FakeTimeBlockRepository
import com.personalos.testing.FakeTimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DemoDataSeederTest {

    private lateinit var metadataDao: FakeAppMetadataDao
    private lateinit var activityRepo: FakeActualActivityRepository
    private lateinit var timeBlockRepo: FakeTimeBlockRepository
    private lateinit var eventRepo: FakeEventRepository
    private lateinit var habitRepo: FakeHabitRepository
    private lateinit var taskRepo: FakeTaskRepository
    private lateinit var p3Repo: FakeP3GrowthRepository
    private lateinit var timeProvider: FakeTimeProvider
    private lateinit var seeder: DemoDataSeeder

    @Before
    fun setUp() {
        metadataDao = FakeAppMetadataDao()
        activityRepo = FakeActualActivityRepository()
        timeBlockRepo = FakeTimeBlockRepository(activityRepo)
        eventRepo = FakeEventRepository()
        habitRepo = FakeHabitRepository()
        taskRepo = FakeTaskRepository(timeBlockRepo)
        p3Repo = FakeP3GrowthRepository()
        timeProvider = FakeTimeProvider()
        seeder = DemoDataSeeder(
            appMetadataDao = metadataDao,
            timeBlockRepository = timeBlockRepo,
            eventRepository = eventRepo,
            actualActivityRepository = activityRepo,
            habitRepository = habitRepo,
            taskRepository = taskRepo,
            p3GrowthRepository = p3Repo,
            completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepo),
            timeProvider = timeProvider,
        )
    }

    @Test
    fun seedIfEmptyOnLaunch_populatesOnceAndIsIdempotent() = runTest {
        assertFalse(seeder.isRunningInstrumentationTest())
        assertTrue(seeder.seedIfEmptyOnLaunch())
        assertFalse(seeder.seedIfEmptyOnLaunch())

        val today = timeProvider.todayIsoDate()
        val tasksCount = taskRepo.observeActiveTasks().first().size
        val blocksToday = timeBlockRepo.observeByDate(today).first()
        val eventsToday = eventRepo.observeByDate(today).first()
        val activitiesToday = activityRepo.observeByDate(today).first()
        val habitsCount = habitRepo.observeActiveHabits().first().size
        val domainsCount = p3Repo.observeActiveLifeDomains().first().size
        val goalsCount = p3Repo.observeActiveGoalsWithMilestones().first().size

        assertEquals(4, tasksCount)
        assertEquals(4, blocksToday.size)
        assertEquals(1, blocksToday.count { it.status == TimeBlockStatus.COMPLETED })
        assertEquals(2, eventsToday.size)
        assertEquals(2, activitiesToday.size)
        assertEquals(3, habitsCount)
        assertEquals(8, domainsCount)
        assertEquals(2, goalsCount)
        assertEquals(2, p3Repo.observeActiveJournalEntries().first().size)
        assertEquals(2, p3Repo.observeActiveReflections().first().size)
        assertEquals(2, p3Repo.observeActiveLearningItems().first().size)
        assertEquals(3, p3Repo.observeActiveSkills().first().size)

        // Calling seedSampleData again preserves counts without duplication
        seeder.seedSampleData()
        assertEquals(tasksCount, taskRepo.observeActiveTasks().first().size)
        assertEquals(blocksToday.size, timeBlockRepo.observeByDate(today).first().size)
        assertEquals(habitsCount, habitRepo.observeActiveHabits().first().size)
        assertEquals(goalsCount, p3Repo.observeActiveGoalsWithMilestones().first().size)
    }

    private class FakeAppMetadataDao : AppMetadataDao {
        private val entries = MutableStateFlow<Map<String, AppMetadataEntity>>(emptyMap())

        override suspend fun upsert(entry: AppMetadataEntity) {
            entries.value = entries.value + (entry.key to entry)
        }

        override suspend fun getByKey(key: String): AppMetadataEntity? = entries.value[key]

        override fun observeByKey(key: String): Flow<AppMetadataEntity?> =
            entries.map { it[key] }

        override suspend fun deleteByKey(key: String) {
            entries.value = entries.value - key
        }
    }
}
