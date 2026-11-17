package com.personalos.data.local.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonalOSMigrationTest {
    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        PersonalOSDatabase::class.java,
    )

    @Test
    fun createDatabaseVersion1_succeedsWithExportedSchema() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO app_metadata (`key`, value, updated_at)
                VALUES ('bootstrap', 'ready', 1794940200000)
                """.trimIndent(),
            )
            db.query("SELECT `key`, value, updated_at FROM app_metadata").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("bootstrap", cursor.getString(0))
                assertEquals("ready", cursor.getString(1))
                assertEquals(1794940200000L, cursor.getLong(2))
            }
        }
    }

    private companion object {
        const val TEST_DB = "personal_os_migration_test.db"
    }
}
