package com.personalos.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.TaskEntity
import com.personalos.data.local.entity.TimeBlockEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeBlockDaoTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var dao: TimeBlockDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PersonalOSDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.timeBlockDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun observeByDate_ordersBlocksByStartAtAscending() = runTest {
        val afternoon = entity(id = "tb-2", title = "Afternoon Review", date = "2026-11-17", startAt = 20_000L, endAt = 30_000L)
        val morning = entity(id = "tb-1", title = "Morning Focus", date = "2026-11-17", startAt = 10_000L, endAt = 15_000L)
        val otherDay = entity(id = "tb-3", title = "Next Day", date = "2026-11-18", startAt = 5_000L, endAt = 9_000L)

        dao.upsert(afternoon)
        dao.upsert(morning)
        dao.upsert(otherDay)

        val dayBlocks = dao.observeByDate("2026-11-17").first()
        assertEquals(listOf("tb-1", "tb-2"), dayBlocks.map { it.id })
    }

    @Test
    fun observeByDateRangeAndTaskId_returnsExpectedLinkedBlocks() = runTest {
        database.taskDao().upsert(
            TaskEntity(
                id = "task-1",
                title = "Parent Task",
                description = null,
                status = "NOT_STARTED",
                priority = "MEDIUM",
                deadlineDate = null,
                isArchived = false,
                archivedAt = null,
                createdAt = 1_000L,
                updatedAt = 1_000L,
            ),
        )
        val firstForTask = entity(id = "tb-1", date = "2026-11-17", startAt = 10_000L, endAt = 15_000L, taskId = "task-1")
        val secondForTask = entity(id = "tb-2", date = "2026-11-18", startAt = 20_000L, endAt = 25_000L, taskId = "task-1")
        val standalone = entity(id = "tb-3", date = "2026-11-20", startAt = 10_000L, endAt = 15_000L, taskId = null)

        dao.upsert(firstForTask)
        dao.upsert(secondForTask)
        dao.upsert(standalone)

        val rangeBlocks = dao.observeByDateRange("2026-11-17", "2026-11-18").first()
        assertEquals(listOf("tb-1", "tb-2"), rangeBlocks.map { it.id })

        val taskBlocks = dao.observeByTaskId("task-1").first()
        assertEquals(listOf("tb-1", "tb-2"), taskBlocks.map { it.id })
    }

    @Test
    fun upsertUpdateAndDelete_workCleanly() = runTest {
        val initial = entity(id = "tb-1", title = "Plan A", status = "PLANNED")
        dao.upsert(initial)
        assertEquals("Plan A", dao.getById("tb-1")?.title)

        val completed = initial.copy(status = "COMPLETED", updatedAt = 5_000L)
        dao.upsert(completed)
        assertEquals("COMPLETED", dao.getById("tb-1")?.status)

        dao.deleteById("tb-1")
        assertNull(dao.getById("tb-1"))
    }

    private fun entity(
        id: String,
        title: String = "Focus Session",
        date: String = "2026-11-17",
        startAt: Long = 10_000L,
        endAt: Long = 20_000L,
        status: String = "PLANNED",
        taskId: String? = null,
    ): TimeBlockEntity = TimeBlockEntity(
        id = id,
        title = title,
        date = date,
        startAt = startAt,
        endAt = endAt,
        zoneId = "Asia/Makassar",
        status = status,
        taskId = taskId,
        habitId = null,
        note = null,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )
}
