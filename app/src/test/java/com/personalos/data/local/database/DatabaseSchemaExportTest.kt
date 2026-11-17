package com.personalos.data.local.database

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DatabaseSchemaExportTest {
    @Test
    fun exportedSchemaV1_existsAndDefinesAppMetadataTable() {
        val content = readExportedSchema(version = 1)
        assertTrue(content.contains("\"version\": 1"))
        assertTrue(content.contains("\"tableName\": \"app_metadata\""))
        assertTrue(content.contains("\"columnName\": \"key\""))
        assertTrue(content.contains("\"columnName\": \"value\""))
        assertTrue(content.contains("\"columnName\": \"updated_at\""))
    }

    @Test
    fun exportedSchemaV2_existsAndDefinesTimeBlocksTable() {
        val content = readExportedSchema(version = 2)
        assertTrue(content.contains("\"version\": 2"))
        assertTrue(content.contains("\"tableName\": \"time_blocks\""))
        listOf(
            "id",
            "title",
            "date",
            "start_at",
            "end_at",
            "zone_id",
            "status",
            "task_id",
            "habit_id",
            "note",
            "created_at",
            "updated_at",
        ).forEach { column ->
            assertTrue("Expected column $column in v2 schema", content.contains("\"columnName\": \"$column\""))
        }
        listOf(
            "index_time_blocks_date_start_at",
            "index_time_blocks_status",
            "index_time_blocks_task_id",
            "index_time_blocks_habit_id",
        ).forEach { indexName ->
            assertTrue("Expected index $indexName in v2 schema", content.contains(indexName))
        }
    }

    private fun readExportedSchema(version: Int): String {
        val relativeSchemaPath =
            "schemas/com.personalos.data.local.database.PersonalOSDatabase/$version.json"
        val schemaFile = listOf(
            File(relativeSchemaPath),
            File("app/$relativeSchemaPath"),
        ).firstOrNull { it.exists() }

        assertTrue(
            "Expected Room exported schema $version.json to exist at $relativeSchemaPath",
            schemaFile != null && schemaFile.isFile,
        )
        return schemaFile!!.readText()
    }
}
