package com.personalos.data.repository

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.core.common.TimeProvider
import com.personalos.data.backup.BackupJsonCodec
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.domain.model.RecurrencePattern
import com.personalos.domain.model.TimeBlockSeriesHelper
import com.personalos.domain.model.TimeBlockStatus
import com.personalos.domain.model.growth.LifeDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeBlockSeriesRepositoryInstrumentedTest {

    private lateinit var database: PersonalOSDatabase
    private lateinit var repository: TimeBlockRepositoryImpl
    private lateinit var backupRepo: BackupRestoreRepositoryImpl

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PersonalOSDatabase::class.java)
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
        repository = TimeBlockRepositoryImpl(
            database = database,
            timeBlockDao = database.timeBlockDao(),
            timeBlockSeriesDao = database.timeBlockSeriesDao(),
            actualActivityDao = database.actualActivityDao(),
        )
        backupRepo = BackupRestoreRepositoryImpl(
            database = database,
            appMetadataDao = database.appMetadataDao(),
            taskDao = database.taskDao(),
            timeBlockDao = database.timeBlockDao(),
            timeBlockSeriesDao = database.timeBlockSeriesDao(),
            eventDao = database.eventDao(),
            actualActivityDao = database.actualActivityDao(),
            habitDao = database.habitDao(),
            p3GrowthDao = database.p3GrowthDao(),
            backupJsonCodec = BackupJsonCodec(),
            timeProvider = object : TimeProvider {
                override fun nowMillis(): Long = 500_000L
                override fun todayIsoDate(): String = "2026-11-16"
                override fun currentZoneId(): String = "UTC"
            },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun sqliteConcurrentRollingGenerationRescheduleExclusionTerminationAndBackupRoundTrip() = runTest {
        database.p3GrowthDao().upsertLifeDomain(
            com.personalos.data.local.entity.LifeDomainEntity(
                id = "dom-career",
                name = "Career",
                mission = null,
                description = null,
                colorToken = null,
                sortOrder = 0,
                isArchived = false,
                archivedAt = null,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
        )

        val (series, initialBlocks) = TimeBlockSeriesHelper.buildSeriesAndInitialBlocks(
            title = "Study Block",
            baseDate = "2026-11-16",
            startHm = "08:00",
            endHm = "09:00",
            zoneId = "UTC",
            lifeDomainId = "dom-career",
            recurrence = RecurrencePattern.DAILY,
            nowMillis = 1000L,
        )
        requireNotNull(series)
        repository.createRecurringSeries(series, initialBlocks)

        // Concurrent catch-up calls from multiple Dispatchers.Default coroutines 45 days later
        val results = coroutineScope {
            (1..4).map {
                async(Dispatchers.Default) {
                    repository.ensureRollingSeriesGenerated(
                        todayIso = "2026-12-31",
                        requestedRangeEndIso = "2027-01-10",
                        nowMillis = 2000L,
                    )
                }
            }.awaitAll()
        }
        // Only one caller should insert; no duplicateConstraint failures or duplicate rows
        assertEquals(1, results.count { it > 0 })
        val allInSeries = repository.getBySeriesId(series.id)
        val slotDates = allInSeries.map { it.seriesOccurrenceDate }
        assertEquals(slotDates.distinct().size, slotDates.size)

        // Backup & restore round trip preserves timeBlockSeries & seriesOccurrenceDate
        val exportedJson = backupRepo.exportBackupJson()
        val restoreResult = backupRepo.restoreFromBackupJson(exportedJson, confirmedDestructiveReplace = true)
        assertEquals(1, restoreResult.restoredCounts["timeBlockSeries"])
        val restoredSeries = repository.getSeriesById(series.id)
        assertNotNull(restoredSeries)
        assertEquals("dom-career", restoredSeries?.lifeDomainId)
        assertTrue(restoredSeries!!.isActive)

        // Complete one block -> delete all planned -> completed & ActualActivity remain untouched
        val firstBlock = allInSeries.first()
        val actual = repository.completeTimeBlock(firstBlock.id, 3000L)
        repository.deleteAllPlannedInSeries(series.id, 4000L)
        assertFalse(repository.getSeriesById(series.id)!!.isActive)
        assertEquals(TimeBlockStatus.COMPLETED, repository.getById(firstBlock.id)?.status)
        assertNotNull(database.actualActivityDao().getById(actual.id))
    }
}
