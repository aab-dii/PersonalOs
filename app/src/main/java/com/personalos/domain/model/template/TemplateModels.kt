package com.personalos.domain.model.template

import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.model.TaskPriority

const val TEMPLATE_FORMAT_ID = "personal_os_template"
const val CURRENT_TEMPLATE_FORMAT_VERSION = 1
const val LEGACY_TEMPLATE_FORMAT_VERSION = 0

enum class ImportConflictStrategy {
    SKIP_CONFLICTS,
    IMPORT_AS_NEW,
}

data class TemplateHabitDef(
    val id: String? = null,
    val name: String,
    val description: String? = null,
    val trackingType: HabitTrackingType,
    val frequency: HabitFrequency,
    val targetValue: Double,
    val unit: String? = null,
)

data class TemplateTaskDef(
    val id: String? = null,
    val title: String,
    val description: String? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val deadlineDate: String? = null,
)

data class TemplateLifeDomainDef(
    val id: String? = null,
    val name: String,
    val description: String? = null,
    val colorToken: String? = null,
    val sortOrder: Int = 0,
)

data class TemplatePayload(
    val format: String = TEMPLATE_FORMAT_ID,
    val formatVersion: Int = CURRENT_TEMPLATE_FORMAT_VERSION,
    val templateName: String,
    val habits: List<TemplateHabitDef> = emptyList(),
    val tasks: List<TemplateTaskDef> = emptyList(),
    val lifeDomains: List<TemplateLifeDomainDef> = emptyList(),
)

data class ImportConflictItem(
    val entityType: String,
    val identifier: String,
    val reason: String,
)

data class TemplateImportPreview(
    val templateName: String,
    val proposedHabitsCount: Int,
    val proposedTasksCount: Int,
    val proposedLifeDomainsCount: Int = 0,
    val conflicts: List<ImportConflictItem>,
    val warnings: List<String>,
    val payload: TemplatePayload,
)

sealed interface TemplateValidationResult {
    data class Valid(
        val payload: TemplatePayload,
        val warnings: List<String>,
    ) : TemplateValidationResult

    data class Invalid(
        val errors: List<String>,
    ) : TemplateValidationResult
}

data class TemplateImportExecutionResult(
    val importedHabitsCount: Int,
    val importedTasksCount: Int,
    val importedLifeDomainsCount: Int = 0,
    val skippedConflictsCount: Int,
    val warnings: List<String>,
)
