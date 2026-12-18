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
import androidx.compose.material.icons.sharp.AccountBalance
import androidx.compose.material.icons.sharp.AdminPanelSettings
import androidx.compose.material.icons.sharp.Badge
import androidx.compose.material.icons.sharp.BookmarkAdded
import androidx.compose.material.icons.sharp.Call
import androidx.compose.material.icons.sharp.CheckCircle
import androidx.compose.material.icons.sharp.Email
import androidx.compose.material.icons.sharp.Emergency
import androidx.compose.material.icons.sharp.Gavel
import androidx.compose.material.icons.sharp.Groups
import androidx.compose.material.icons.sharp.Info
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.OfficialFestContent
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.StateContainer
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openEmailAddress
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState

@Composable
fun HelpScreen(
    emergencyContactsState: UiState<List<EmergencyContact>>,
    contingentsState: UiState<List<Contingent>>,
    myContingentId: String?,
    staffSession: StaffSessionState,
    onSelectMyContingent: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStaffLogin: () -> Unit,
    onOpenAdmin: () -> Unit,
    officialContent: OfficialFestContent = OfficialFestContent(),
    onOpenRegistration: () -> Unit = {},
    onOpenCommittee: () -> Unit = {},
    onOpenRulesInfo: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(FestSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
    ) {
        // Quick Action: My Schedule & Settings
        item {
            FestCard(
                onClick = onOpenSettings,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                modifier = Modifier.testTag("help_open_settings")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .padding(FestSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Sharp.BookmarkAdded,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(R.string.tile_settings_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Sharp.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Festival Guides & Information
        item {
            Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = onOpenCommittee,
                        shape = FestDimens.CardShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = FestDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.Sharp.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                        Text(stringResource(R.string.tile_committee), maxLines = 1)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    OutlinedButton(
                        onClick = onOpenRulesInfo,
                        shape = FestDimens.CardShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = FestDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.Sharp.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                        Text(stringResource(R.string.tile_rules_info), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenAbout,
                        shape = FestDimens.CardShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = FestDimens.MinTouchTarget)
                    ) {
                        Icon(Icons.Sharp.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                        Text(stringResource(R.string.tile_about), maxLines = 1)
                    }
                }
            }
        }

        // Official Festival Contacts Section
        item {
            FestSectionHeader(
                title = stringResource(R.string.emergency_contacts_title),
                icon = Icons.Sharp.Emergency,
                iconTint = AlertCrimson
            )
        }

        if (officialContent.contacts.isNotEmpty()) {
            items(officialContent.contacts) { contact ->
                FestCard(borderColor = AlertCrimson.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = contact.role,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(FestSpacing.xxs))
                            if (!contact.phone.isNullOrBlank()) {
                                Text(
                                    text = contact.phone,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else if (!contact.email.isNullOrBlank()) {
                                Text(
                                    text = contact.email,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        val phone = contact.phone
                        val email = contact.email
                        if (!phone.isNullOrBlank()) {
                            Button(
                                onClick = { dialPhoneNumber(context, phone, onError = onShowMessage) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AlertCrimson,
                                    contentColor = Color.White
                                ),
                                shape = FestDimens.CardShape,
                                modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                            ) {
                                Icon(Icons.Sharp.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text(stringResource(R.string.call_now))
                            }
                        } else if (!email.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { openEmailAddress(context, email, officialContent.festival.brandName, onError = onShowMessage) },
                                shape = FestDimens.CardShape,
                                modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                            ) {
                                Icon(Icons.Sharp.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text(stringResource(R.string.email_now))
                            }
                        }
                    }
                }
            }
        } else {
            item {
                StateContainer(
                    state = emergencyContactsState,
                    emptyMessage = stringResource(R.string.to_be_announced)
                ) { contacts ->
                    Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                        contacts.forEach { contact ->
                            FestCard(borderColor = AlertCrimson.copy(alpha = 0.35f)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                        Text(
                                            text = contact.phone,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(FestSpacing.sm))
                                    Button(
                                        onClick = { dialPhoneNumber(context, contact.phone, onError = onShowMessage) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = AlertCrimson,
                                            contentColor = Color.White
                                        ),
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier
                                            .heightIn(min = FestDimens.MinTouchTarget)
                                            .testTag("call_emergency_${contact.id}")
                                    ) {
                                        Icon(Icons.Sharp.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                                        Text(stringResource(R.string.call_now))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // BHU Emergency Contact Numbers
        item {
            FestCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                borderColor = AlertCrimson.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    FestSectionHeader(
                        title = "BHU Emergency Contact Numbers",
                        icon = Icons.Sharp.Emergency
                    )
                    val bhuEmergencyGroups = listOf(
                        "1. Chief Proctor Office, BHU" to listOf("0542 2369 134", "0542 2369 242", "+91 88872 55334"),
                        "2. B.H.U. Control Room" to listOf("0542 2369 242"),
                        "3. S.S.H. Emergency Ward" to listOf("0542 2309 308", "0542 2309 309"),
                        "4. Ambulance BHU" to listOf("0542 2369 088", "0542 2369 033")
                    )
                    bhuEmergencyGroups.forEach { (title, phones) ->
                        FestCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(FestSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                ) {
                                    phones.forEach { phone ->
                                        Button(
                                            onClick = { dialPhoneNumber(context, phone, onError = onShowMessage) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AlertCrimson,
                                                contentColor = Color.White
                                            ),
                                            shape = FestDimens.PillShape
                                        ) {
                                            Icon(
                                                imageVector = Icons.Sharp.Call,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(phone, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Contingent Rules Summary from Brochure
        if (officialContent.contingent.maxStrength > 0) {
            item {
                val cont = officialContent.contingent
                FestCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                    ) {
                        Text(
                            text = "Max Contingent Strength: ${cont.maxStrength}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = cont.composition,
                            style = MaterialTheme.typography.bodySmall
                        )
                        cont.notes.forEach { note ->
                            Text(
                                text = "• $note",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Searchable Contingents Directory
        item {
            Spacer(modifier = Modifier.height(FestSpacing.xs))
            FestSectionHeader(
                title = stringResource(R.string.contingents_title),
                icon = Icons.Sharp.Groups
            )
            Spacer(modifier = Modifier.height(FestSpacing.xs))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_contingents)) },
                leadingIcon = { Icon(Icons.Sharp.Search, contentDescription = null) },
                singleLine = true,
                shape = FestDimens.CardShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contingents_search_input")
            )
        }

        when (contingentsState) {
            is UiState.Success -> {
                val filtered = contingentsState.data.filter { cont ->
                    val q = searchQuery.trim().lowercase()
                    q.isEmpty() ||
                        cont.universityName.lowercase().contains(q) ||
                        cont.state.lowercase().contains(q) ||
                        cont.contactPerson.lowercase().contains(q)
                }
                if (filtered.isEmpty()) {
                    item {
                        StateContainer(
                            state = UiState.Success(emptyList<Contingent>()),
                            emptyMessage = if (contingentsState.data.isEmpty()) {
                                stringResource(R.string.contingents_empty_placeholder)
                            } else {
                                stringResource(R.string.empty_results)
                            }
                        ) {}
                    }
                } else {
                    items(filtered, key = { it.id }) { contingent ->
                        val isSelected = contingent.id == myContingentId
                        FestCard(
                            borderColor = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                            }
                        ) {
                            Column(modifier = Modifier.padding(FestSpacing.md)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = contingent.universityName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = FestDimens.PillShape
                                    ) {
                                        Text(
                                            text = contingent.state,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                Text(
                                    text = contingent.contactPerson,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.sm))
                                if (isSelected) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Sharp.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                                        Text(
                                            text = stringResource(R.string.my_contingent_active),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onSelectMyContingent(contingent.id) },
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                                    ) {
                                        Text(stringResource(R.string.set_my_contingent))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    StateContainer(state = contingentsState, emptyMessage = stringResource(R.string.empty_results)) {}
                }
            }
        }

        // Discreet Staff Login / Admin Footer Link
        item {
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (staffSession is StaffSessionState.Authenticated) {
                    TextButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier
                            .heightIn(min = FestDimens.MinTouchTarget)
                            .testTag("help_admin_link")
                    ) {
                        Icon(Icons.Sharp.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                        Text("${stringResource(R.string.tile_admin)} (${staffSession.role.wireValue})")
                    }
                } else {
                    TextButton(
                        onClick = onOpenStaffLogin,
                        modifier = Modifier
                            .heightIn(min = FestDimens.MinTouchTarget)
                            .testTag("staff_login_link")
                    ) {
                        Text(
                            text = stringResource(R.string.staff_login_link),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
