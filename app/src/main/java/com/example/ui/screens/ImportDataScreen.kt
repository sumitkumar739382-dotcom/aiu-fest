package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.importexport.ImportRowStatus
import com.example.data.importexport.RegistrationField
import com.example.data.importexport.ScheduleField
import com.example.data.model.ImportBatchRecord
import com.example.ui.components.FestCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.theme.LocalFestDarkTheme
import com.example.ui.theme.StatusClosedRedDark
import com.example.ui.theme.StatusCrowdedOrange
import com.example.ui.theme.StatusCrowdedOrangeDark
import com.example.ui.theme.StatusOpenGreen
import com.example.ui.theme.StatusOpenGreenDark
import com.example.ui.viewmodel.ImportMode
import com.example.ui.viewmodel.ImportUiState

@Composable
fun ImportDataTab(
    importUiState: ImportUiState,
    importBatches: List<ImportBatchRecord>,
    onSelectMode: (ImportMode) -> Unit,
    onLoadFile: (Uri) -> Unit,
    onUpdateRegistrationColumn: (RegistrationField, Int?) -> Unit,
    onUpdateScheduleColumn: (ScheduleField, Int?) -> Unit,
    onCommitImport: () -> Unit,
    onUndoLastImport: () -> Unit
) {
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onLoadFile(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(FestSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
    ) {
        item {
            FestCard {
                Column(modifier = Modifier.padding(FestSpacing.md), verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                    Text("Import Dataset", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Select CSV (UTF-8) or Excel (.xlsx) up to 5,000 rows. Registrations stay private; schedules update public events and performer slots.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                        FilterChip(
                            selected = importUiState.mode == ImportMode.REGISTRATIONS,
                            onClick = { onSelectMode(ImportMode.REGISTRATIONS) },
                            label = { Text("Registrations") },
                            modifier = Modifier.testTag("import_mode_registrations")
                        )
                        FilterChip(
                            selected = importUiState.mode == ImportMode.SCHEDULE,
                            onClick = { onSelectMode(ImportMode.SCHEDULE) },
                            label = { Text("Schedule") },
                            modifier = Modifier.testTag("import_mode_schedule")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        Button(
                            onClick = {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !importUiState.isBusy,
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .testTag("import_pick_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(if (importUiState.fileName.isBlank()) "Choose CSV / XLSX" else "Change File")
                        }

                        if (importBatches.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onUndoLastImport,
                                enabled = !importUiState.isBusy,
                                shape = FestDimens.CardShape,
                                modifier = Modifier
                                    .heightIn(min = FestDimens.MinTouchTarget)
                                    .testTag("import_undo_button")
                            ) {
                                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text("Undo last")
                            }
                        }
                    }

                    if (importUiState.fileName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(
                                text = "Loaded: ${importUiState.fileName} (${importUiState.sheet?.rows?.size ?: 0} rows)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (importUiState.isBusy) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Processing import…", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (!importUiState.statusMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = FestDimens.CardShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = importUiState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(FestSpacing.sm)
                            )
                        }
                    }
                }
            }
        }

        val sheet = importUiState.sheet
        if (sheet != null && sheet.headers.isNotEmpty()) {
            item {
                FestCard {
                    Column(modifier = Modifier.padding(FestSpacing.md), verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                        Text("Column Mapping", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (importUiState.mode == ImportMode.REGISTRATIONS) {
                            RegistrationField.entries.forEach { field ->
                                ColumnMappingRow(
                                    fieldLabel = if (field.required) "${field.label} *" else field.label,
                                    headers = sheet.headers,
                                    selectedCol = importUiState.registrationMapping[field],
                                    onSelectCol = { onUpdateRegistrationColumn(field, it) }
                                )
                            }
                        } else {
                            ScheduleField.entries.forEach { field ->
                                ColumnMappingRow(
                                    fieldLabel = if (field.required) "${field.label} *" else field.label,
                                    headers = sheet.headers,
                                    selectedCol = importUiState.scheduleMapping[field],
                                    onSelectCol = { onUpdateScheduleColumn(field, it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        val regPreview = importUiState.registrationPreview
        if (regPreview != null) {
            item {
                PreviewSummaryCard(
                    total = regPreview.totalRows,
                    valid = regPreview.validCount,
                    duplicate = regPreview.duplicateCount,
                    invalid = regPreview.invalidCount,
                    extraWarning = if (regPreview.unknownEventCount > 0) {
                        "${regPreview.unknownEventCount} rows reference an event title not yet created in Events."
                    } else null,
                    isBusy = importUiState.isBusy,
                    onCommit = onCommitImport
                )
            }
            items(regPreview.previewRows, key = { "reg_${it.rowNumber}" }) { row ->
                PreviewRowCard(
                    rowNumber = row.rowNumber,
                    primary = "${row.name.ifBlank { "(No name)" }} • ${row.university.ifBlank { "(No university)" }}",
                    secondary = "${row.event} • Team: ${row.teamSize}",
                    status = row.status,
                    message = row.warningOrError
                )
            }
        }

        val schedPreview = importUiState.schedulePreview
        if (schedPreview != null) {
            item {
                PreviewSummaryCard(
                    total = schedPreview.totalRows,
                    valid = schedPreview.validCount,
                    duplicate = schedPreview.duplicateCount,
                    invalid = schedPreview.invalidCount,
                    extraWarning = if (schedPreview.unmatchedVenues.isNotEmpty()) {
                        "Unmatched venues (will use fallback campus venue): ${schedPreview.unmatchedVenues.joinToString(", ")}"
                    } else null,
                    isBusy = importUiState.isBusy,
                    onCommit = onCommitImport
                )
            }
            items(schedPreview.previewRows, key = { "sched_${it.rowNumber}" }) { row ->
                PreviewRowCard(
                    rowNumber = row.rowNumber,
                    primary = "#${row.order} ${row.performerName.ifBlank { "(No performer)" }} • ${row.university}",
                    secondary = "${row.eventTitle} (Day ${row.day}) • ${row.startTime}–${row.endTime} @ ${row.venueName}",
                    status = row.status,
                    message = row.warningOrError
                )
            }
        }

        if (importBatches.isNotEmpty()) {
            item {
                Text("Recent Import Batches", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(importBatches, key = { it.id }) { batch ->
                FestCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${batch.importType.uppercase()} • ${batch.fileName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${batch.createdCount} records created • ID: ${batch.id}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnMappingRow(
    fieldLabel: String,
    headers: List<String>,
    selectedCol: Int?,
    onSelectCol: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = fieldLabel,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = FestDimens.CardShape,
                modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
            ) {
                Text(
                    text = selectedCol?.let { headers.getOrNull(it) } ?: "Unmapped",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("Unmapped") },
                    onClick = {
                        expanded = false
                        onSelectCol(null)
                    }
                )
                headers.forEachIndexed { idx, header ->
                    DropdownMenuItem(
                        text = { Text("${idx + 1}. $header") },
                        onClick = {
                            expanded = false
                            onSelectCol(idx)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewSummaryCard(
    total: Int,
    valid: Int,
    duplicate: Int,
    invalid: Int,
    extraWarning: String?,
    isBusy: Boolean,
    onCommit: () -> Unit
) {
    val isDark = LocalFestDarkTheme.current
    val validColor = if (isDark) StatusOpenGreenDark else StatusOpenGreen
    val dupColor = if (isDark) StatusCrowdedOrangeDark else StatusCrowdedOrange
    val invColor = if (isDark) StatusClosedRedDark else AlertCrimson

    FestCard {
        Column(modifier = Modifier.padding(FestSpacing.md), verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
            Text("Validation Preview (first 20 of $total rows)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                item { SummaryChip("Valid: $valid", validColor) }
                item { SummaryChip("Duplicate: $duplicate", dupColor) }
                item { SummaryChip("Invalid: $invalid", invColor) }
            }
            if (!extraWarning.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(FestSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                        Text(extraWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
            Button(
                onClick = onCommit,
                enabled = valid > 0 && !isBusy,
                shape = FestDimens.CardShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = FestDimens.MinTouchTarget)
                    .testTag("import_commit_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(FestSpacing.xs))
                Text("Commit $valid Valid Records")
            }
        }
    }
}

@Composable
private fun SummaryChip(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = FestDimens.PillShape
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
        )
    }
}

@Composable
private fun PreviewRowCard(
    rowNumber: Int,
    primary: String,
    secondary: String,
    status: ImportRowStatus,
    message: String?
) {
    val isDark = LocalFestDarkTheme.current
    val (tint, icon) = when (status) {
        ImportRowStatus.VALID -> (if (isDark) StatusOpenGreenDark else StatusOpenGreen) to Icons.Rounded.CheckCircle
        ImportRowStatus.DUPLICATE -> (if (isDark) StatusCrowdedOrangeDark else StatusCrowdedOrange) to Icons.Rounded.WarningAmber
        ImportRowStatus.INVALID -> (if (isDark) StatusClosedRedDark else AlertCrimson) to Icons.Rounded.Error
    }
    FestCard(
        borderColor = tint.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FestSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
        ) {
            Icon(icon, contentDescription = status.name, tint = tint, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Row $rowNumber: $primary", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(secondary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!message.isNullOrBlank()) {
                    Text(message, style = MaterialTheme.typography.labelSmall, color = tint)
                }
            }
        }
    }
}
