package com.personalos.data.backup

import com.personalos.core.common.DateTimeUtils
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority
import com.personalos.domain.model.template.CURRENT_TEMPLATE_FORMAT_VERSION
import com.personalos.domain.model.template.LEGACY_TEMPLATE_FORMAT_VERSION
import com.personalos.domain.model.template.TEMPLATE_FORMAT_ID
import com.personalos.domain.model.template.TemplateHabitDef
import com.personalos.domain.model.template.TemplateLifeDomainDef
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateTaskDef
import com.personalos.domain.model.template.TemplateValidationResult
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TemplateJsonCodec @Inject constructor() {

    fun encode(payload: TemplatePayload): String {
        val dto = TemplatePayloadDto(
            format = payload.format,
            formatVersion = payload.formatVersion,
            templateName = payload.templateName,
            habits = payload.habits.map {
                TemplateHabitDto(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    trackingType = it.trackingType.name,
                    frequency = it.frequency.name,
                    targetValue = it.targetValue,
                    unit = it.unit,
                )
            },
            tasks = payload.tasks.map {
                TemplateTaskDto(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    priority = it.priority.name,
                    deadlineDate = it.deadlineDate,
                )
            },
            lifeDomains = payload.lifeDomains.map {
                TemplateLifeDomainDto(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    colorToken = it.colorToken,
                    sortOrder = it.sortOrder,
                )
            },
        )
        return JsonValidationSupport.codecJson.encodeToString(dto)
    }

    fun decodeAndValidate(rawJson: String): TemplateValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val root = JsonValidationSupport.parseRootObject(rawJson, errors)
            ?: return TemplateValidationResult.Invalid(errors)

        val format = JsonValidationSupport.requireString(root, "format", errors, "template root")
        if (format != null && format != TEMPLATE_FORMAT_ID) {
            errors += "Invalid format '$format'. Expected '$TEMPLATE_FORMAT_ID'."
        }

        val version = JsonValidationSupport.requireInt(root, "formatVersion", errors, "template root")
        if (version != null) {
            when {
                version > CURRENT_TEMPLATE_FORMAT_VERSION -> {
                    errors += "Unsupported future template formatVersion: $version " +
                        "(maximum supported is $CURRENT_TEMPLATE_FORMAT_VERSION)."
                }
                version < LEGACY_TEMPLATE_FORMAT_VERSION -> {
                    errors += "Unsupported template formatVersion: $version."
                }
            }
        }

        if (version == CURRENT_TEMPLATE_FORMAT_VERSION && root["templateName"] == null) {
            errors += "Missing required field 'templateName' in template root."
        }

        if (errors.isNotEmpty()) {
            return TemplateValidationResult.Invalid(errors)
        }

        JsonValidationSupport.collectUnknownKeys(root, KNOWN_ROOT_KEYS, "template root", warnings)
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["habits"] as? JsonArray,
            KNOWN_HABIT_KEYS,
            "habits",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["tasks"] as? JsonArray,
            KNOWN_TASK_KEYS,
            "tasks",
            warnings,
        )
        JsonValidationSupport.collectUnknownArrayItemKeys(
            root["lifeDomains"] as? JsonArray,
            KNOWN_LIFE_DOMAIN_KEYS,
            "lifeDomains",
            warnings,
        )

        val dto = runCatching {
            JsonValidationSupport.codecJson.decodeFromJsonElement<TemplatePayloadDto>(root)
        }.getOrElse { ex ->
            return TemplateValidationResult.Invalid(
                listOf("Invalid template structure: ${ex.message}"),
            )
        }

        val templateName = dto.templateName?.trim().orEmpty().ifBlank {
            if (version == LEGACY_TEMPLATE_FORMAT_VERSION) {
                warnings += "Migrated legacy template formatVersion 0 with default templateName."
                "Imported Template"
            } else {
                errors += "Template 'templateName' must not be blank."
                ""
            }
        }

        val habits = dto.habits.mapIndexedNotNull { idx, item ->
            runCatching {
                val name = item.name.trim()
                require(name.isNotBlank()) { "Habit name must not be blank" }
                val trackingType = HabitTrackingType.valueOf(item.trackingType)
                val frequency = HabitFrequency.valueOf(item.frequency)
                require(item.targetValue > 0.0 && item.targetValue.isFinite()) {
                    "targetValue must be positive"
                }
                if (trackingType == HabitTrackingType.BINARY) {
                    require(item.targetValue == 1.0) { "Binary habit targetValue must be 1.0" }
                }
                require(item.id == null || item.id.isNotBlank()) { "Habit id must not be blank" }
                TemplateHabitDef(
                    id = item.id,
                    name = name,
                    description = item.description?.trim()?.ifBlank { null },
                    trackingType = trackingType,
                    frequency = frequency,
                    targetValue = item.targetValue,
                    unit = item.unit?.trim()?.ifBlank { null },
                )
            }.getOrElse { ex ->
                errors += "habits[$idx]: ${ex.message ?: "invalid habit definition"}"
                null
            }
        }

        val tasks = dto.tasks.mapIndexedNotNull { idx, item ->
            runCatching {
                val title = item.title.trim()
                require(title.isNotBlank()) { "Task title must not be blank" }
                val priority = TaskPriority.valueOf(item.priority)
                if (item.deadlineDate != null) {
                    DateTimeUtils.parseIsoDate(item.deadlineDate)
                }
                require(item.id == null || item.id.isNotBlank()) { "Task id must not be blank" }
                TemplateTaskDef(
                    id = item.id,
                    title = title,
                    description = item.description?.trim()?.ifBlank { null },
                    priority = priority,
                    deadlineDate = item.deadlineDate,
                )
            }.getOrElse { ex ->
                errors += "tasks[$idx]: ${ex.message ?: "invalid task definition"}"
                null
            }
        }

        val lifeDomains = dto.lifeDomains.mapIndexedNotNull { idx, item ->
            runCatching {
                val name = item.name.trim()
                require(name.isNotBlank()) { "LifeDomain name must not be blank" }
                require(item.id == null || item.id.isNotBlank()) { "LifeDomain id must not be blank" }
                TemplateLifeDomainDef(
                    id = item.id,
                    name = name,
                    description = item.description?.trim()?.ifBlank { null },
                    colorToken = item.colorToken?.trim()?.ifBlank { null },
                    sortOrder = item.sortOrder,
                )
            }.getOrElse { ex ->
                errors += "lifeDomains[$idx]: ${ex.message ?: "invalid life domain definition"}"
                null
            }
        }

        JsonValidationSupport.findDuplicateIds(habits.mapNotNull { it.id }, "template Habit", errors)
        JsonValidationSupport.findDuplicateIds(tasks.mapNotNull { it.id }, "template Task", errors)
        JsonValidationSupport.findDuplicateIds(lifeDomains.mapNotNull { it.id }, "template LifeDomain", errors)

        if (errors.isNotEmpty()) {
            return TemplateValidationResult.Invalid(errors)
        }

        return TemplateValidationResult.Valid(
            payload = TemplatePayload(
                format = TEMPLATE_FORMAT_ID,
                formatVersion = CURRENT_TEMPLATE_FORMAT_VERSION,
                templateName = templateName,
                habits = habits,
                tasks = tasks,
                lifeDomains = lifeDomains,
            ),
            warnings = warnings,
        )
    }

    @Serializable
    private data class TemplatePayloadDto(
        val format: String,
        val formatVersion: Int,
        val templateName: String? = null,
        val habits: List<TemplateHabitDto> = emptyList(),
        val tasks: List<TemplateTaskDto> = emptyList(),
        val lifeDomains: List<TemplateLifeDomainDto> = emptyList(),
    )

    @Serializable
    private data class TemplateLifeDomainDto(
        val id: String? = null,
        val name: String,
        val description: String? = null,
        val colorToken: String? = null,
        val sortOrder: Int = 0,
    )

    @Serializable
    private data class TemplateHabitDto(
        val id: String? = null,
        val name: String,
        val description: String? = null,
        val trackingType: String,
        val frequency: String,
        val targetValue: Double = 1.0,
        val unit: String? = null,
    )

    @Serializable
    private data class TemplateTaskDto(
        val id: String? = null,
        val title: String,
        val description: String? = null,
        val priority: String = TaskPriority.MEDIUM.name,
        val deadlineDate: String? = null,
    )

    private companion object {
        val KNOWN_ROOT_KEYS = setOf("format", "formatVersion", "templateName", "habits", "tasks", "lifeDomains")
        val KNOWN_HABIT_KEYS = setOf(
            "id", "name", "description", "trackingType", "frequency", "targetValue", "unit",
        )
        val KNOWN_TASK_KEYS = setOf("id", "title", "description", "priority", "deadlineDate")
        val KNOWN_LIFE_DOMAIN_KEYS = setOf("id", "name", "description", "colorToken", "sortOrder")
    }
}
