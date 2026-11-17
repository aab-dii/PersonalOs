package com.personalos.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.EventEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventDaoTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var dao: EventDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PersonalOSDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.eventDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertObserveAndDelete_ordersByStartAtAndFiltersDateRange() = runTest {
        val e2 = eventEntity(id = "ev-2", date = "2026-11-17", startAt = 20_000L, endAt = 25_000L)
        val e1 = eventEntity(id = "ev-1", date = "2026-11-17", startAt = 10_000L, endAt = 15_000L)
        val e3 = eventEntity(id = "ev-3", date = "2026-11-19", startAt = 10_000L, endAt = 15_000L)

        dao.upsert(e2)
        dao.upsert(e1)
        dao.upsert(e3)

        assertEquals(listOf("ev-1", "ev-2"), dao.observeByDate("2026-11-17").first().map { it.id })
        assertEquals(
            listOf("ev-1", "ev-2", "ev-3"),
            dao.observeByDateRange("2026-11-17", "2026-11-20").first().map { it.id },
        )

        dao.deleteById("ev-1")
        assertNull(dao.getById("ev-1"))
    }

    private fun eventEntity(
        id: String,
        date: String,
        startAt: Long,
        endAt: Long,
    ): EventEntity = EventEntity(
        id = id,
        title = "Meeting $id",
        date = date,
        startAt = startAt,
        endAt = endAt,
        zoneId = "Asia/Makassar",
        status = "SCHEDULED",
        location = "Office",
        note = null,
        createdAt = 1_000L,
        updatedAt = 1_000L,
    )
}
