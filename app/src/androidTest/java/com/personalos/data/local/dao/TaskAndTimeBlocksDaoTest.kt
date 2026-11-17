package com.personalos.data.local.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.repository.TaskRepositoryImpl
import com.personalos.domain.model.Task
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.TaskStatus
import com.personalos.domain.model.TimeBlock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskAndTimeBlocksDaoTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var taskRepository: TaskRepositoryImpl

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
        taskRepository = TaskRepositoryImpl(
            database = database,
            taskDao = database.taskDao(),
            timeBlockDao = database.timeBlockDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun oneTask_canOwnMultipleTimeBlocks_andPriorityOrderingWorks() = runTest {
        val low = Task(
            id = "task-low",
            title = "Organize notes",
            priority = TaskPriority.LOW,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val high = Task(
            id = "task-high",
            title = "Prepare presentation",
            priority = TaskPriority.HIGH,
            deadlineDate = "2026-11-19",
            createdAt = 2_000L,
            updatedAt = 2_000L,
        )
        taskRepository.upsert(low)
        taskRepository.upsert(high)

        val active = taskRepository.observeActiveTasks().first()
        assertEquals(listOf("task-high", "task-low"), active.map { it.id })

        taskRepository.scheduleTimeBlockForTask(
            taskId = "task-high",
            timeBlock = TimeBlock(
                id = "tb-1",
                title = "Outline slides",
                date = "2026-11-17",
                startAt = 10_000L,
                endAt = 20_000L,
                zoneId = "Asia/Makassar",
                taskId = "task-high",
                createdAt = 3_000L,
                updatedAt = 3_000L,
            ),
        )
        taskRepository.scheduleTimeBlockForTask(
            taskId = "task-high",
            timeBlock = TimeBlock(
                id = "tb-2",
                title = "Rehearse slides",
                date = "2026-11-18",
                startAt = 15_000L,
                endAt = 25_000L,
                zoneId = "Asia/Makassar",
                taskId = "task-high",
                createdAt = 4_000L,
                updatedAt = 4_000L,
            ),
        )

        val taskWithBlocks = taskRepository.observeTaskWithTimeBlocks("task-high").first()
        assertEquals(2, taskWithBlocks?.timeBlocks?.size)
        assertEquals(listOf("tb-1", "tb-2"), taskWithBlocks?.timeBlocks?.map { it.id })
    }

    @Test
    fun deletingTask_setsNullOnLinkedTimeBlocksWithoutDeletingThem() = runTest {
        val task = Task(
            id = "task-del",
            title = "Draft spec",
            status = TaskStatus.IN_PROGRESS,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        taskRepository.upsert(task)
        taskRepository.scheduleTimeBlockForTask(
            taskId = "task-del",
            timeBlock = TimeBlock(
                id = "tb-linked",
                title = "Drafting session",
                date = "2026-11-17",
                startAt = 10_000L,
                endAt = 20_000L,
                zoneId = "Asia/Makassar",
                taskId = "task-del",
                createdAt = 2_000L,
                updatedAt = 2_000L,
            ),
        )

        database.taskDao().deleteById("task-del")

        val survivingBlock = database.timeBlockDao().getById("tb-linked")
        assertTrue(survivingBlock != null)
        assertNull(survivingBlock?.taskId)
    }
}
