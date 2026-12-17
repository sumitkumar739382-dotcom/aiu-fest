package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.LocalUserPrefs
import com.example.data.model.Contingent
import com.example.data.model.FestEvent
import com.example.data.model.Venue
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndScheduleScreen(
    prefs: LocalUserPrefs,
    eventsState: UiState<List<FestEvent>>,
    venuesState: UiState<List<Venue>>,
    contingentsState: UiState<List<Contingent>>,
    staffSession: StaffSessionState,
    onBack: () -> Unit,
    onOpenEvent: (String) -> Unit,
    onRemoveSavedEvent: (FestEvent, String) -> Unit,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (String) -> Unit,
    onContingentChange: (String?) -> Unit,
    onOpenStaffLogin: () -> Unit,
    onOpenAdmin: () -> Unit,
    onStaffSignedOut: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var showContingentPicker by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val savedEvents = remember(events, prefs.savedEventIds) {
        events.filter { prefs.savedEventIds.contains(it.id) }
    }
    val venueMap = remember(venuesState) {
        (venuesState as? UiState.Success)?.data?.associateBy { it.id }.orEmpty()
    }
    val contingents = (contingentsState as? UiState.Success)?.data.orEmpty()
    val myContingent = contingents.find { it.id == prefs.myContingentId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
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
            // My Schedule section
            item {
                FestSectionHeader(
                    title = stringResource(R.string.my_schedule_title),
                    icon = Icons.Rounded.BookmarkAdded,
                    trailing = if (savedEvents.isNotEmpty()) "${savedEvents.size}" else null
                )
            }

            if (savedEvents.isEmpty()) {
                item {
                    FestCard(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = stringResource(R.string.no_saved_events),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(FestSpacing.md)
                        )
                    }
                }
            } else {
                items(savedEvents, key = { it.id }) { event ->
                    val venueName = venueMap[event.venueId]?.name
                        ?: event.venueId.ifBlank { stringResource(R.string.to_be_announced) }
                    val scheduleSubtitle = if (event.day > 0) {
                        "${stringResource(R.string.day_label, event.day)} • ${event.startTime.ifBlank { stringResource(R.string.to_be_announced) }} • $venueName"
                    } else {
                        "${stringResource(R.string.schedule_publish_soon)} • $venueName"
                    }
                    FestCard(onClick = { onOpenEvent(event.id) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(FestSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                Text(
                                    text = scheduleSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                    Text(
                                        text = stringResource(R.string.reminder_set_msg),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveSavedEvent(event, venueName) },
                                modifier = Modifier.testTag("remove_schedule_${event.id}")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from schedule")
                            }
                        }
                    }
                }
            }

            // Preferences Card: Language, Theme, My Contingent
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        Text(
                            text = stringResource(R.string.language_setting),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                            FilterChip(
                                selected = prefs.languageCode == "en",
                                onClick = { onLanguageChange("en") },
                                label = { Text("English") },
                                modifier = Modifier.testTag("lang_chip_en")
                            )
                            FilterChip(
                                selected = prefs.languageCode == "hi",
                                onClick = { onLanguageChange("hi") },
                                label = { Text("हिन्दी") },
                                modifier = Modifier.testTag("lang_chip_hi")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Text(
                            text = stringResource(R.string.theme_setting),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                            FilterChip(
                                selected = prefs.themeMode == "system",
                                onClick = { onThemeChange("system") },
                                label = { Text(stringResource(R.string.theme_system)) },
                                modifier = Modifier.testTag("theme_chip_system")
                            )
                            FilterChip(
                                selected = prefs.themeMode == "light",
                                onClick = { onThemeChange("light") },
                                label = { Text(stringResource(R.string.theme_light)) },
                                modifier = Modifier.testTag("theme_chip_light")
                            )
                            FilterChip(
                                selected = prefs.themeMode == "dark",
                                onClick = { onThemeChange("dark") },
                                label = { Text(stringResource(R.string.theme_dark)) },
                                modifier = Modifier.testTag("theme_chip_dark")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Text(
                            text = stringResource(R.string.contingent_setting),
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedButton(
                            onClick = { showContingentPicker = true },
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .testTag("choose_contingent_button")
                        ) {
                            Text(
                                text = myContingent?.universityName ?: stringResource(R.string.not_selected)
                            )
                        }
                    }
                }
            }

            // About, Privacy Policy, Report a Problem
            item {
                FestCard {
                    Column(modifier = Modifier.padding(FestSpacing.xs)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .clip(FestDimens.CardShape)
                                .clickable { showAboutDialog = true }
                                .padding(horizontal = FestSpacing.sm, vertical = FestSpacing.sm)
                                .testTag("settings_about_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(FestSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text("Kashi Yuva Mahotsav 2027 • 6th-10th Jan 2027 • v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .clip(FestDimens.CardShape)
                                .clickable { showPrivacyDialog = true }
                                .padding(horizontal = FestSpacing.sm, vertical = FestSpacing.sm)
                                .testTag("settings_privacy_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(FestSpacing.sm))
                            Text(stringResource(R.string.privacy_policy_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .clip(FestDimens.CardShape)
                                .clickable {
                                    val mailIntent = buildReportProblemIntent()
                                    runCatching { context.startActivity(mailIntent) }
                                        .onFailure { onShowMessage(context.getString(R.string.email_open_failed)) }
                                }
                                .padding(horizontal = FestSpacing.sm, vertical = FestSpacing.sm)
                                .testTag("settings_report_problem_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(FestSpacing.sm))
                            Text(stringResource(R.string.report_problem_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Staff Portal Card
            item {
                FestCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(
                                text = stringResource(R.string.staff_login_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        when (staffSession) {
                            is StaffSessionState.Authenticated -> {
                                Text(
                                    text = "${staffSession.staff.displayName} (${staffSession.role.wireValue.uppercase()})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                                    Button(
                                        onClick = onOpenAdmin,
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = FestDimens.MinTouchTarget)
                                            .testTag("settings_open_admin")
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                                        Text(stringResource(R.string.tile_admin))
                                    }
                                    OutlinedButton(
                                        onClick = onStaffSignedOut,
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier
                                            .heightIn(min = FestDimens.MinTouchTarget)
                                            .testTag("staff_logout_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                                        Text(stringResource(R.string.logout_button))
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = stringResource(R.string.staff_login_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = onOpenStaffLogin,
                                    modifier = Modifier
                                        .heightIn(min = FestDimens.MinTouchTarget)
                                        .testTag("settings_staff_login_link")
                                ) {
                                    Text(stringResource(R.string.staff_login_link))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContingentPicker) {
        AlertDialog(
            onDismissRequest = { showContingentPicker = false },
            shape = FestDimens.CardShape,
            title = { Text(stringResource(R.string.contingent_setting)) },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    item {
                        TextButton(
                            onClick = {
                                onContingentChange(null)
                                showContingentPicker = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                        ) {
                            Text(stringResource(R.string.not_selected))
                        }
                    }
                    items(contingents, key = { it.id }) { c ->
                        TextButton(
                            onClick = {
                                onContingentChange(c.id)
                                showContingentPicker = false
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                        ) {
                            Text("${c.universityName} (${c.state})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContingentPicker = false }) {
                    Text(stringResource(R.string.close_button))
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            shape = FestDimens.CardShape,
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Text(stringResource(R.string.about_body, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE))
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text(stringResource(R.string.ok_button)) }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            shape = FestDimens.CardShape,
            title = { Text(stringResource(R.string.privacy_policy_title)) },
            text = {
                Text(stringResource(R.string.privacy_policy_body))
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(stringResource(R.string.ok_button)) }
            }
        )
    }
}

internal fun buildReportProblemIntent(): Intent {
    val deviceModel = listOfNotNull(
        Build.MANUFACTURER?.takeIf { it.isNotBlank() },
        Build.MODEL?.takeIf { it.isNotBlank() }
    ).joinToString(" ").ifBlank { "Unknown" }

    val body = buildString {
        appendLine("Please describe the problem:")
        appendLine()
        appendLine()
        appendLine("App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Android version: ${Build.VERSION.RELEASE ?: "Unknown"} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device model: $deviceModel")
    }

    return Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:ambujsingh.sci.2024@bhu.ac.in")
        putExtra(Intent.EXTRA_CC, arrayOf("sumitkumar.sci.2024@bhu.ac.in"))
        putExtra(Intent.EXTRA_SUBJECT, "Kashi Yuva Mahotsav - Problem report")
        putExtra(Intent.EXTRA_TEXT, body)
    }
}
