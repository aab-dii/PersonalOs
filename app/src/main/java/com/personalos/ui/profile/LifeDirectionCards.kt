package com.personalos.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.personalos.core.design.theme.PersonalOSTheme
import com.personalos.domain.model.growth.LifeDomain
import com.personalos.domain.model.growth.PersonalValue
import com.personalos.ui.components.SoftMinimalCard
import com.personalos.ui.components.SoftPrimaryButton
import com.personalos.ui.components.SoftSecondaryButton

@Composable
fun LifeVisionAndValuesCard(
    lifeVision: String,
    values: List<PersonalValue>,
    onEditVision: () -> Unit,
    onAddValue: () -> Unit,
    onArchiveValue: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    SoftMinimalCard {
        Text(
            text = "Life Vision & Values (Optional)",
            style = typography.h4,
            color = colors.textPrimary,
        )
        Text(
            text = lifeVision.ifBlank {
                "Clarify your direction whenever helpful — never required to plan your day."
            },
            style = typography.body,
            color = if (lifeVision.isBlank()) colors.textSecondary else colors.textPrimary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            SoftSecondaryButton(
                text = "Edit Vision",
                onClick = onEditVision,
                modifier = Modifier.weight(1f),
            )
            SoftPrimaryButton(
                text = "+ Value",
                onClick = onAddValue,
                modifier = Modifier.weight(1f),
            )
        }
        values.forEach { value ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = value.title,
                        style = typography.label,
                        color = colors.textPrimary,
                    )
                    value.description?.let { desc ->
                        Text(
                            text = desc,
                            style = typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                }
                TextButton(onClick = { onArchiveValue(value.id) }) {
                    Text("Archive")
                }
            }
        }
    }
}

@Composable
fun LifeDomainsCard(
    domains: List<LifeDomain>,
    onSeedSuggested: () -> Unit,
    onAddDomain: () -> Unit,
    onEditDomain: (LifeDomain) -> Unit,
    onArchiveDomain: (String) -> Unit,
) {
    val colors = PersonalOSTheme.colors
    val spacing = PersonalOSTheme.spacing
    val typography = PersonalOSTheme.typography

    SoftMinimalCard {
        Text(
            text = "Life Domains",
            style = typography.h4,
            color = colors.textPrimary,
        )
        Text(
            text = "Organize areas of life with starter categories or your own custom domains.",
            style = typography.body,
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            SoftSecondaryButton(
                text = "Seed 8 Domains",
                onClick = onSeedSuggested,
                modifier = Modifier.weight(1f),
            )
            SoftPrimaryButton(
                text = "+ Domain",
                onClick = onAddDomain,
                modifier = Modifier.weight(1f),
            )
        }
        if (domains.isEmpty()) {
            Text(
                text = "No active Life Domains yet.",
                style = typography.caption,
                color = colors.textSecondary,
            )
        } else {
            domains.forEach { domain ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = domain.name,
                            style = typography.label,
                            color = colors.textPrimary,
                        )
                        domain.description?.let { desc ->
                            Text(
                                text = desc,
                                style = typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Row {
                        TextButton(onClick = { onEditDomain(domain) }) {
                            Text("Edit")
                        }
                        TextButton(onClick = { onArchiveDomain(domain.id) }) {
                            Text("Archive")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LifeVisionDialog(
    initialVision: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var statement by remember(initialVision) { mutableStateOf(initialVision) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Life Vision") },
        text = {
            OutlinedTextField(
                value = statement,
                onValueChange = { statement = it },
                label = { Text("Vision Statement (Optional)") },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(statement) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun PersonalValueDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, description: String?) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Value or Principle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Value Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Meaning / Note (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, description.ifBlank { null }) },
                enabled = title.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun LifeDomainDialog(
    initialDomain: LifeDomain?,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String?) -> Unit,
) {
    var name by remember(initialDomain) { mutableStateOf(initialDomain?.name.orEmpty()) }
    var description by remember(initialDomain) { mutableStateOf(initialDomain?.description.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialDomain == null) "New Life Domain" else "Edit Life Domain") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Domain Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, description.ifBlank { null }) },
                enabled = name.isNotBlank(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
