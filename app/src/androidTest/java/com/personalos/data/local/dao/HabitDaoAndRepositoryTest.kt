package com.personalos.data.local.dao

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.repository.HabitRepositoryImpl
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitDaoAndRepositoryTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var repository: HabitRepositoryImpl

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
        repository = HabitRepositoryImpl(database, database.habitDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun targetHistoryVersioning_preservesPriorSnapshotsForEarlierLogs() = runTest {
        val habit = Habit(
            id = "hab-water",
            name = "Drink Water",
            trackingType = HabitTrackingType.QUANTITY,
            frequency = HabitFrequency.DAILY,
            unit = "glasses",
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        val initialTarget = HabitTargetHistory(
            id = "th-1",
            habitId = "hab-water",
            targetValue = 6.0,
            frequency = HabitFrequency.DAILY,
            unit = "glasses",
            effectiveFrom = "2026-11-10",
            createdAt = 1_000L,
        )
        repository.createHabitWithInitialTarget(habit, initialTarget)

        val logNov12 = repository.recordHabitLog(
            habitId = "hab-water",
            date = "2026-11-12",
            recordedValue = 6.0,
            nowMillis = 2_000L,
        )
        assertTrue(logNov12.isCompleted)
        assertEquals("th-1", logNov12.targetHistoryId)

        // Increase target effective 2026-11-17
        val updatedTarget = repository.updateHabitTarget(
            habitId = "hab-water",
            newTargetValue = 8.0,
            frequency = HabitFrequency.DAILY,
            unit = "glasses",
            effectiveFrom = "2026-11-17",
            nowMillis = 3_000L,
        )
        assertNotEquals(initialTarget.id, updatedTarget.id)

        // Nov 17 log uses new target 8.0 -> 6.0 is incomplete
        val logNov17 = repository.recordHabitLog(
            habitId = "hab-water",
            date = "2026-11-17",
            recordedValue = 6.0,
            nowMillis = 4_000L,
        )
        assertEquals(updatedTarget.id, logNov17.targetHistoryId)
        assertFalse(logNov17.isCompleted)

        // Updating Nov 17 aggregate updates same log row in-place
        val correctedNov17 = repository.recordHabitLog(
            habitId = "hab-water",
            date = "2026-11-17",
            recordedValue = 8.0,
            nowMillis = 5_000L,
        )
        assertEquals(logNov17.id, correctedNov17.id)
        assertTrue(correctedNov17.isCompleted)

        // Earlier Nov 12 log still retains initial target th-1
        assertEquals("th-1", repository.getLogForDate("hab-water", "2026-11-12")?.targetHistoryId)
        assertEquals(2, repository.observeTargetHistory("hab-water").first().size)
    }

    @Test
    fun binaryAndDurationHabits_enforceUniqueDailyConstraintAndArchival() = runTest {
        val binary = Habit(
            id = "hab-read",
            name = "Read 15 min",
            trackingType = HabitTrackingType.BINARY,
            frequency = HabitFrequency.DAILY,
            createdAt = 1_000L,
            updatedAt = 1_000L,
        )
        repository.createHabitWithInitialTarget(
            habit = binary,
            initialTarget = HabitTargetHistory(
                id = "th-read",
                habitId = "hab-read",
                targetValue = 1.0,
                frequency = HabitFrequency.DAILY,
                effectiveFrom = "2026-11-17",
                createdAt = 1_000L,
            ),
        )
        repository.recordHabitLog("hab-read", "2026-11-17", 1.0, nowMillis = 2_000L)

        // Inserting a second distinct HabitLog row for the same (habit_id, date) violates unique index
        var threwUnique = false
        try {
            database.habitDao().insertLog(
                HabitLogEntity(
                    id = "duplicate-log-id",
                    habitId = "hab-read",
                    targetHistoryId = "th-read",
                    date = "2026-11-17",
                    recordedValue = 1.0,
                    isCompleted = true,
                    note = null,
                    createdAt = 3_000L,
                    updatedAt = 3_000L,
                ),
            )
        } catch (_: SQLiteConstraintException) {
            threwUnique = true
        }
        assertTrue(threwUnique)

        repository.archiveHabit("hab-read", nowMillis = 4_000L)
        assertTrue(repository.observeActiveHabits().first().isEmpty())
        assertEquals(1, repository.observeAllHabits().first().size)
    }
}
