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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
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
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.StateContainer
import com.example.ui.components.dialPhoneNumber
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
    onOpenAdmin: () -> Unit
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
                            imageVector = Icons.Rounded.BookmarkAdded,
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
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Emergency Contacts Section
        item {
            FestSectionHeader(
                title = stringResource(R.string.emergency_contacts_title),
                icon = Icons.Rounded.Emergency,
                iconTint = AlertCrimson
            )
        }

        item {
            StateContainer(
                state = emergencyContactsState,
                emptyMessage = stringResource(R.string.empty_results)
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
                                    onClick = { dialPhoneNumber(context, contact.phone) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AlertCrimson,
                                        contentColor = Color.White
                                    ),
                                    shape = FestDimens.CardShape,
                                    modifier = Modifier
                                        .heightIn(min = FestDimens.MinTouchTarget)
                                        .testTag("call_emergency_${contact.id}")
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                                    Text(stringResource(R.string.call_now))
                                }
                            }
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
                icon = Icons.Rounded.Groups
            )
            Spacer(modifier = Modifier.height(FestSpacing.xs))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(stringResource(R.string.search_contingents)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
                            emptyMessage = stringResource(R.string.empty_results)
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
                                            imageVector = Icons.Rounded.CheckCircle,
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
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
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
