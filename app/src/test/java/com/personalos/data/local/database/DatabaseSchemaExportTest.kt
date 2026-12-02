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

    @Test
    fun exportedSchemaV3_existsAndDefinesEventsAndActualActivitiesTables() {
        val content = readExportedSchema(version = 3)
        assertTrue(content.contains("\"version\": 3"))
        assertTrue(content.contains("\"tableName\": \"events\""))
        assertTrue(content.contains("\"tableName\": \"actual_activities\""))
        assertTrue(content.contains("\"onDelete\": \"SET NULL\""))
        assertTrue(content.contains("index_actual_activities_time_block_id"))
        assertTrue(content.contains("\"unique\": true"))
    }

    @Test
    fun exportedSchemaV4_existsAndDefinesHabitTablesAndUniqueDailyLogIndex() {
        val content = readExportedSchema(version = 4)
        assertTrue(content.contains("\"version\": 4"))
        assertTrue(content.contains("\"tableName\": \"habits\""))
        assertTrue(content.contains("\"tableName\": \"habit_target_history\""))
        assertTrue(content.contains("\"tableName\": \"habit_logs\""))
        assertTrue(content.contains("index_habit_logs_habit_id_date"))
        assertTrue(content.contains("\"onDelete\": \"RESTRICT\""))
    }

    @Test
    fun exportedSchemaV5_existsAndDefinesTasksTableAndTimeBlockForeignKey() {
        val content = readExportedSchema(version = 5)
        assertTrue(content.contains("\"version\": 5"))
        assertTrue(content.contains("\"tableName\": \"tasks\""))
        assertTrue(content.contains("\"tableName\": \"time_blocks\""))
        assertTrue(content.contains("\"table\": \"tasks\""))
        assertTrue(content.contains("\"onDelete\": \"SET NULL\""))
    }

    @Test
    fun exportedSchemaV6_existsAndDefinesP3GrowthTables() {
        val content = readExportedSchema(version = 6)
        assertTrue(content.contains("\"version\": 6"))
        listOf(
            "life_domains",
            "personal_values",
            "goals",
            "milestones",
            "journal_entries",
            "reflection_entries",
            "learning_items",
            "skill_competencies",
        ).forEach { table ->
            assertTrue("Expected table $table in v6 schema", content.contains("\"tableName\": \"$table\""))
        }
    }

    @Test
    fun exportedSchemaV7_existsAndDefinesLifeDomainsMissionColumn() {
        val content = readExportedSchema(version = 7)
        assertTrue(content.contains("\"version\": 7"))
        assertTrue(content.contains("\"tableName\": \"life_domains\""))
        assertTrue(content.contains("\"columnName\": \"mission\""))
        assertTrue(content.contains("\"columnName\": \"description\""))
    }

    @Test
    fun exportedSchemaV8_existsAndDefinesTaskRecurrenceColumn() {
        val content = readExportedSchema(version = 8)
        assertTrue(content.contains("\"version\": 8"))
        assertTrue(content.contains("\"tableName\": \"tasks\""))
        assertTrue(content.contains("\"columnName\": \"recurrence_pattern\""))
    }

    @Test
    fun exportedSchemaV9_existsAndDefinesMissionColumnsAndForeignKeys() {
        val content = readExportedSchema(version = 9)
        assertTrue(content.contains("\"version\": 9"))
        assertTrue(content.contains("\"columnName\": \"life_domain_id\""))
        assertTrue(content.contains("\"columnName\": \"series_id\""))
        assertTrue(content.contains("\"columnName\": \"recurrence_days\""))
        assertTrue(content.contains("\"table\": \"life_domains\""))
        assertTrue(content.contains("\"onDelete\": \"SET NULL\""))
    }

    @Test
    fun exportedSchemaV10_existsAndDefinesTimeBlockSeriesAndUniqueOccurrenceIndex() {
        val content = readExportedSchema(version = 10)
        assertTrue(content.contains("\"version\": 10"))
        assertTrue(content.contains("\"tableName\": \"time_block_series\""))
        assertTrue(content.contains("\"columnName\": \"series_occurrence_date\""))
        assertTrue(content.contains("\"columnName\": \"anchor_date\""))
        assertTrue(content.contains("\"columnName\": \"excluded_dates\""))
        assertTrue(content.contains("index_time_blocks_series_id_series_occurrence_date"))
        assertTrue(content.contains("\"unique\": true"))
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
