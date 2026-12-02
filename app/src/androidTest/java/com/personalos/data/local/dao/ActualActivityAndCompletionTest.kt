package com.personalos.data.local.dao

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.TaskEntity
import com.personalos.data.repository.ActualActivityRepositoryImpl
import com.personalos.data.repository.TimeBlockRepositoryImpl
import com.personalos.domain.model.ActualActivity
import com.personalos.domain.model.TimeBlock
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.usecase.CompleteTimeBlockUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActualActivityAndCompletionTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var timeBlockRepository: TimeBlockRepositoryImpl
    private lateinit var actualActivityRepository: ActualActivityRepositoryImpl
    private lateinit var completeTimeBlockUseCase: CompleteTimeBlockUseCase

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
        timeBlockRepository = TimeBlockRepositoryImpl(
            database = database,
            timeBlockDao = database.timeBlockDao(),
            timeBlockSeriesDao = database.timeBlockSeriesDao(),
            actualActivityDao = database.actualActivityDao(),
        )
        runBlocking {
            database.taskDao().upsert(
                TaskEntity(
                    id = "task-1",
                    title = "Linked Task",
                    description = null,
                    status = "IN_PROGRESS",
                    priority = "HIGH",
                    deadlineDate = null,
                    isArchived = false,
                    archivedAt = null,
                    createdAt = 1_000L,
                    updatedAt = 1_000L,
                ),
            )
        }
        actualActivityRepository = ActualActivityRepositoryImpl(database.actualActivityDao())
        completeTimeBlockUseCase = CompleteTimeBlockUseCase(timeBlockRepository)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun completeTimeBlock_isAtomicAndIdempotentAcrossRepeatedCalls() = runTest {
        val block = sampleBlock(id = "tb-1")
        timeBlockRepository.upsert(block)

        val firstActivity = completeTimeBlockUseCase(timeBlockId = "tb-1", nowMillis = 5_000L)
        val secondActivity = completeTimeBlockUseCase(timeBlockId = "tb-1", nowMillis = 6_000L)

        assertEquals(firstActivity.id, secondActivity.id)
        assertEquals("tb-1", firstActivity.timeBlockId)
        assertEquals(TimeBlockStatus.COMPLETED, timeBlockRepository.getById("tb-1")?.status)

        val dayActivities = actualActivityRepository.observeByDate("2026-11-17").first()
        assertEquals(1, dayActivities.size)
    }

    @Test
    fun skippingTimeBlock_doesNotCreateActualActivity() = runTest {
        timeBlockRepository.upsert(sampleBlock(id = "tb-skip"))

        val updated = timeBlockRepository.updateStatus(
            id = "tb-skip",
            targetStatus = TimeBlockStatus.SKIPPED,
            nowMillis = 5_000L,
        )

        assertEquals(TimeBlockStatus.SKIPPED, updated.status)
        assertNull(actualActivityRepository.getByTimeBlockId("tb-skip"))
        assertEquals(0, actualActivityRepository.observeByDate("2026-11-17").first().size)
    }

    @Test
    fun deletingOriginatingTimeBlock_preservesActualActivityWithNullReference() = runTest {
        timeBlockRepository.upsert(sampleBlock(id = "tb-delete"))
        val generated = completeTimeBlockUseCase(timeBlockId = "tb-delete", nowMillis = 5_000L)

        timeBlockRepository.deleteById("tb-delete")

        assertNull(timeBlockRepository.getById("tb-delete"))
        val survived = actualActivityRepository.getById(generated.id)
        assertNotNull(survived)
        assertNull(survived?.timeBlockId)
        assertEquals("Deep Work", survived?.name)
    }

    @Test
    fun spontaneousActivity_persistsWithoutTimeBlock_andCancelledBlockCannotComplete() = runTest {
        val spontaneous = ActualActivity.spontaneous(
            name = "Evening Run",
            date = "2026-11-17",
            durationMillis = 1_800_000L,
            zoneId = "Asia/Makassar",
            nowMillis = 9_000L,
            id = "act-spont",
        )
        actualActivityRepository.upsert(spontaneous)
        assertEquals(1, actualActivityRepository.observeByDate("2026-11-17").first().size)

        timeBlockRepository.upsert(sampleBlock(id = "tb-cancel", status = TimeBlockStatus.CANCELLED))
        var threw = false
        try {
            completeTimeBlockUseCase(timeBlockId = "tb-cancel", nowMillis = 9_500L)
        } catch (_: IllegalStateException) {
            threw = true
        }
        assertEquals(true, threw)
        assertNull(actualActivityRepository.getByTimeBlockId("tb-cancel"))
    }

    private fun sampleBlock(
        id: String,
        status: TimeBlockStatus = TimeBlockStatus.PLANNED,
    ): TimeBlock = TimeBlock(
        id = id,
        title = "Deep Work",
        date = "2026-11-17",
        startAt = 10_000L,
        endAt = 3_610_000L,
        zoneId = "Asia/Makassar",
        status = status,
        taskId = "task-1",
        habitId = null,
        note = "Focus session",
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )
}
