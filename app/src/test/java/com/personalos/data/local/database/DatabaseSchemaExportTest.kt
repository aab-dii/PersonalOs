package com.personalos.data.local.database

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DatabaseSchemaExportTest {
    @Test
    fun exportedSchemaV1_existsAndDefinesAppMetadataTable() {
        val relativeSchemaPath =
            "schemas/com.personalos.data.local.database.PersonalOSDatabase/1.json"
        val schemaFile = listOf(
            File(relativeSchemaPath),
            File("app/$relativeSchemaPath"),
        ).firstOrNull { it.exists() }

        assertTrue(
            "Expected Room exported schema 1.json to exist at $relativeSchemaPath",
            schemaFile != null && schemaFile.isFile,
        )

        val content = schemaFile!!.readText()
        assertTrue(content.contains("\"version\": 1"))
        assertTrue(content.contains("\"tableName\": \"app_metadata\""))
        assertTrue(content.contains("\"columnName\": \"key\""))
        assertTrue(content.contains("\"columnName\": \"value\""))
        assertTrue(content.contains("\"columnName\": \"updated_at\""))
    }
}
