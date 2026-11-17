package com.personalos.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.entity.AppMetadataEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppMetadataDaoTest {
    private lateinit var database: PersonalOSDatabase
    private lateinit var dao: AppMetadataDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PersonalOSDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.appMetadataDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertAndGetByKey_persistsAndOverwritesEntry() = runTest {
        assertNull(dao.getByKey("schema_seed"))

        val initial = AppMetadataEntity(key = "schema_seed", value = "v1", updatedAt = 1000L)
        dao.upsert(initial)
        assertEquals(initial, dao.getByKey("schema_seed"))

        val updated = AppMetadataEntity(key = "schema_seed", value = "v1_verified", updatedAt = 2000L)
        dao.upsert(updated)
        assertEquals(updated, dao.getByKey("schema_seed"))
    }

    @Test
    fun observeByKey_emitsLatestValue() = runTest {
        val entry = AppMetadataEntity(key = "p0_check", value = "ok", updatedAt = 3000L)
        dao.upsert(entry)

        val observed = dao.observeByKey("p0_check").first()
        assertEquals(entry, observed)
    }
}
