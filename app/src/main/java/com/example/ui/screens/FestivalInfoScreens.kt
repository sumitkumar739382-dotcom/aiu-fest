package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OfficialFestContent
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.openWebUrl
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommitteeScreen(
    content: OfficialFestContent,
    onBack: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val comm = content.organisingCommittee
    val q = searchQuery.trim().lowercase()

    val leadership = remember(comm) {
        listOf(
            "Patron" to comm.patron,
            "Organising Secretary" to comm.organisingSecretary,
            "Cultural Co-ordinator" to comm.culturalCoordinator,
            "Joint Secretary" to comm.jointSecretary
        ).filter { it.second.name.isNotBlank() }
    }

    val filteredCore = remember(comm.coreCommittee, q) {
        if (q.isEmpty()) comm.coreCommittee
        else comm.coreCommittee.filter {
            it.name.lowercase().contains(q) ||
                it.department.lowercase().contains(q) ||
                it.responsibility.lowercase().contains(q)
        }
    }

    val filteredMembers = remember(comm.members, q) {
        if (q.isEmpty()) comm.members
        else comm.members.filter {
            it.name.lowercase().contains(q) || it.role.lowercase().contains(q)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.committee_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("committee_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search committee member, role, or department") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (leadership.isNotEmpty() && q.isEmpty()) {
                item {
                    FestSectionHeader(
                        title = "Key Office Bearers",
                        icon = Icons.Rounded.Badge
                    )
                    Spacer(modifier = Modifier.height(FestSpacing.xs))
                    Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                        leadership.forEach { (title, member) ->
                            FestCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                                Column(modifier = Modifier.padding(FestSpacing.md)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = member.role,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredCore.isNotEmpty()) {
                item {
                    FestSectionHeader(
                        title = "Core Committee",
                        icon = Icons.Rounded.Groups,
                        trailing = "${filteredCore.size}"
                    )
                }
                items(filteredCore) { member ->
                    FestCard {
                        Column(modifier = Modifier.padding(FestSpacing.md)) {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = member.responsibility,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = member.department,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (filteredMembers.isNotEmpty()) {
                item {
                    FestSectionHeader(
                        title = "Organising Committee Members",
                        icon = Icons.Rounded.Groups,
                        trailing = "${filteredMembers.size}"
                    )
                }
                items(filteredMembers) { member ->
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
                                    text = member.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = member.role,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            val filteredDevs = content.developerTeam.filter {
                q.isEmpty() || "${it.name} ${it.details}".lowercase().contains(q)
            }
            if (filteredDevs.isNotEmpty()) {
                item {
                    FestSectionHeader(
                        title = "Developer Team",
                        icon = Icons.Rounded.Code,
                        trailing = "${filteredDevs.size}"
                    )
                }
                items(filteredDevs, key = { "dev_${it.name}" }) { dev ->
                    FestCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) {
                        Column(modifier = Modifier.padding(FestSpacing.md)) {
                            Text(
                                text = dev.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (dev.details.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dev.details,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(
    content: OfficialFestContent,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val reg = content.registration
    val pay = reg.payment
    val copiedMsg = stringResource(R.string.copied_to_clipboard)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.registration_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("registration_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            // Key Dates & Fees
            item {
                FestCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Deadlines & Fees",
                            icon = Icons.Rounded.Event
                        )
                        InfoLine("Provisional Registration Deadline", reg.provisionalDeadline)
                        InfoLine("Detailed Entry Deadline", reg.detailedEntryDeadline)
                        InfoLine("Festival Dates", content.festival.dates.display)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        InfoLine("Registration Fee", "Rs ${reg.feePerIndividualINR} per individual (${reg.feeAppliesTo})")
                        InfoLine("Caution Deposit", "Rs ${reg.cautionDepositINR} (${reg.cautionDepositNote})")
                    }
                }
            }

            // Official Links
            item {
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    Button(
                        onClick = {
                            openWebUrl(context, content.festival.registrationPortal) { onShowMessage(it) }
                        },
                        shape = FestDimens.CardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = FestDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                        Text(stringResource(R.string.open_portal))
                    }
                    OutlinedButton(
                        onClick = {
                            openWebUrl(context, content.festival.registrationManual) { onShowMessage(it) }
                        },
                        shape = FestDimens.CardShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = FestDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                        Text(stringResource(R.string.open_manual))
                    }
                }
            }

            // Bank Payment Details
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "Bank Payment Details",
                            icon = Icons.Rounded.AccountBalance
                        )
                        InfoLine("Payment Mode", pay.mode)
                        InfoLine("Bank", pay.bank)
                        InfoLine("Branch", pay.branch)
                        InfoLine("Account Name", pay.accountName)
                        InfoLine("Account Number", pay.accountNumber)
                        InfoLine("IFSC", pay.ifsc)
                        InfoLine("MICR", pay.micr)
                        Spacer(modifier = Modifier.height(FestSpacing.xs))
                        OutlinedButton(
                            onClick = {
                                val text = buildString {
                                    appendLine("Account Name: ${pay.accountName}")
                                    appendLine("Bank: ${pay.bank}, ${pay.branch}")
                                    appendLine("Account Number: ${pay.accountNumber}")
                                    appendLine("IFSC: ${pay.ifsc}")
                                    appendLine("MICR: ${pay.micr}")
                                    append("Mode: ${pay.mode}")
                                }
                                clipboard.setText(AnnotatedString(text))
                                onShowMessage(copiedMsg)
                            },
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(stringResource(R.string.copy_details))
                        }
                    }
                }
            }

            // Registration Steps
            if (reg.steps.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Registration Steps",
                                icon = Icons.Rounded.Payments,
                                trailing = "${reg.steps.size}"
                            )
                            reg.steps.forEachIndexed { idx, step ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = FestDimens.PillShape
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(FestSpacing.sm))
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Document Checklist
            if (reg.checklist.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = "Reporting Checklist",
                                icon = Icons.Rounded.CheckCircle,
                                trailing = "${reg.checklist.size}"
                            )
                            reg.checklist.forEach { itemText ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = FestSpacing.xs)
                                    )
                                    Text(
                                        text = itemText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
