package com.personalos.domain.repository

import com.personalos.domain.model.template.ImportConflictStrategy
import com.personalos.domain.model.template.TemplateImportExecutionResult
import com.personalos.domain.model.template.TemplateImportPreview
import com.personalos.domain.model.template.TemplatePayload
import com.personalos.domain.model.template.TemplateValidationResult

interface TemplateImportRepository {
    fun encodeTemplateJson(payload: TemplatePayload): String

    fun validateTemplateJson(rawJson: String): TemplateValidationResult

    suspend fun previewTemplateImport(rawJson: String): TemplateImportPreview

    suspend fun applyTemplateImport(
        rawJson: String,
        strategy: ImportConflictStrategy,
    ): TemplateImportExecutionResult
}
