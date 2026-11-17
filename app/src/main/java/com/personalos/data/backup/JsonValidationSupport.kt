package com.personalos.data.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal object JsonValidationSupport {
    const val MAX_IMPORT_CHAR_LENGTH = 10 * 1024 * 1024 // 10 MiB safety guard

    val codecJson: Json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun parseRootObject(
        rawJson: String,
        errors: MutableList<String>,
    ): JsonObject? {
        if (rawJson.isBlank()) {
            errors += "Input JSON is empty."
            return null
        }
        if (rawJson.length > MAX_IMPORT_CHAR_LENGTH) {
            errors += "Input JSON exceeds maximum supported size ($MAX_IMPORT_CHAR_LENGTH chars)."
            return null
        }
        val element = runCatching { codecJson.parseToJsonElement(rawJson) }.getOrElse { ex ->
            errors += "Malformed JSON: ${ex.message ?: "parse failure"}"
            return null
        }
        val root = element as? JsonObject
        if (root == null) {
            errors += "JSON root must be an object."
            return null
        }
        return root
    }

    fun requireString(
        obj: JsonObject,
        key: String,
        errors: MutableList<String>,
        context: String,
    ): String? {
        val primitive = obj[key] as? JsonPrimitive
        val value = if (primitive?.isString == true) primitive.content else null
        if (value.isNullOrBlank()) {
            errors += "Missing or blank required string '$key' in $context."
            return null
        }
        return value
    }

    fun requireInt(
        obj: JsonObject,
        key: String,
        errors: MutableList<String>,
        context: String,
    ): Int? {
        val primitive = obj[key] as? JsonPrimitive
        val value = if (primitive != null && !primitive.isString) primitive.intOrNull else null
        if (value == null) {
            errors += "Missing or invalid integer '$key' in $context."
            return null
        }
        return value
    }

    fun collectUnknownKeys(
        obj: JsonObject,
        knownKeys: Set<String>,
        location: String,
        warnings: MutableList<String>,
    ) {
        val unknown = obj.keys.filterNot { it in knownKeys }
        if (unknown.isNotEmpty()) {
            warnings += "Unsupported field(s) in $location: ${unknown.sorted().joinToString(", ")}"
        }
    }

    fun collectUnknownArrayItemKeys(
        array: JsonArray?,
        knownKeys: Set<String>,
        collectionName: String,
        warnings: MutableList<String>,
    ) {
        array?.forEachIndexed { index, element ->
            val obj = element as? JsonObject ?: return@forEachIndexed
            collectUnknownKeys(obj, knownKeys, "$collectionName[$index]", warnings)
        }
    }

    fun findDuplicateIds(
        ids: List<String>,
        entityLabel: String,
        errors: MutableList<String>,
    ) {
        val seen = HashSet<String>()
        ids.forEach { id ->
            if (!seen.add(id)) {
                errors += "Duplicate $entityLabel id: '$id'."
            }
        }
    }
}
