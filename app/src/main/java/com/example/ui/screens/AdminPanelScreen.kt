package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.importexport.RegistrationField
import com.example.data.importexport.ScheduleField
import com.example.data.model.AppConfig
import com.example.data.model.AuditLogEntry
import com.example.data.model.Contingent
import com.example.data.model.FestEvent
import com.example.data.model.ImportBatchRecord
import com.example.data.model.Notice
import com.example.data.model.ParticipantRecord
import com.example.data.model.Performer
import com.example.data.model.RoleGuard
import com.example.data.model.StaffMember
import com.example.data.model.Venue
import com.example.ui.components.LiveStatusBadge
import com.example.ui.viewmodel.ImportMode
import com.example.ui.viewmodel.ImportUiState
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    staffSession: StaffSessionState,
    eventsState: UiState<List<FestEvent>>,
    venuesState: UiState<List<Venue>>,
    noticesState: UiState<List<Notice>>,
    contingentsState: UiState<List<Contingent>>,
    participantsList: List<ParticipantRecord>,
    importBatches: List<ImportBatchRecord>,
    importUiState: ImportUiState,
    staffList: List<StaffMember>,
    auditLogs: List<AuditLogEntry>,
    appConfig: AppConfig,
    observePerformers: (String) -> Flow<List<Performer>>,
    onBack: () -> Unit,
    onOpenPasswordChange: () -> Unit,
    onSaveEvent: (FestEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSavePerformer: (String, Performer) -> Unit,
    onDeletePerformer: (String, String) -> Unit,
    onReorderPerformers: (String, List<Performer>) -> Unit,
    onSaveVenue: (Venue) -> Unit,
    onSetVenueStatus: (Venue, String) -> Unit,
    onPostNotice: (Notice) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSaveContingent: (Contingent) -> Unit,
    onDeleteContingent: (String) -> Unit,
    onSelectImportMode: (ImportMode) -> Unit,
    onLoadImportFile: (Uri) -> Unit,
    onUpdateRegistrationColumn: (RegistrationField, Int?) -> Unit,
    onUpdateScheduleColumn: (ScheduleField, Int?) -> Unit,
    onCommitImport: () -> Unit,
    onUndoLastImport: () -> Unit,
    onSaveStaffMember: (StaffMember) -> Unit,
    onDeleteStaffMember: (String) -> Unit,
    onUpdateAppConfig: (Boolean, String, Int) -> Unit,
    onSeedCloud: () -> Unit
) {
    val authSession = staffSession as? StaffSessionState.Authenticated
    if (authSession == null || !RoleGuard.canAccessAdmin(authSession.role, authSession.staff.disabled)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.tile_admin)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Staff authorization required.")
            }
        }
        return
    }

    if (authSession.requiresPasswordChange) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.set_new_password_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))
                Text(stringResource(R.string.set_new_password_desc), style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onOpenPasswordChange, modifier = Modifier.testTag("admin_goto_set_password")) {
                    Text(stringResource(R.string.set_new_password_title))
                }
            }
        }
        return
    }

    val canManageContent = RoleGuard.canManageFestivalContent(authSession.role, authSession.staff.disabled)
    val canDeleteNotices = RoleGuard.canManageNotices(authSession.role, authSession.staff.disabled)
    val isDeveloper = RoleGuard.canManageStaffAccounts(authSession.role, authSession.staff.disabled)

    val tabs = buildList {
        if (canManageContent) {
            add("Events")
            add("Venues")
        }
        add("Notices")
        if (canManageContent) {
            add("Contingents")
            add("Import Data")
            add("Participants")
        }
        if (isDeveloper) {
            add("Dev & Staff")
            add("Audit Log")
        }
    }

    var selectedTab by remember(tabs) { mutableIntStateOf(0) }
    val activeTab = tabs.getOrNull(selectedTab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)))

    var editingEvent by remember { mutableStateOf<FestEvent?>(null) }
    var managingScheduleEvent by remember { mutableStateOf<FestEvent?>(null) }
    var showAddEvent by remember { mutableStateOf(false) }
    var editingVenue by remember { mutableStateOf<Venue?>(null) }
    var showAddVenue by remember { mutableStateOf(false) }
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showAddContingent by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var showAddStaff by remember { mutableStateOf(false) }

    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val venues = (venuesState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val contingents = (contingentsState as? UiState.Success)?.data.orEmpty()

    val activeDeveloperCount = remember(staffList) {
        staffList.count { it.role.equals("developer", ignoreCase = true) && !it.disabled }
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.tile_admin)} • ${authSession.role.wireValue.uppercase()}") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        },
        floatingActionButton = {
            when (activeTab) {
                "Events" -> FloatingActionButton(onClick = { showAddEvent = true }, modifier = Modifier.testTag("admin_add_event")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Event")
                }
                "Venues" -> FloatingActionButton(onClick = { showAddVenue = true }, modifier = Modifier.testTag("admin_add_venue")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Venue")
                }
                "Notices" -> FloatingActionButton(onClick = { showNoticeDialog = true }, modifier = Modifier.testTag("admin_add_notice")) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Publish Notice")
                }
                "Contingents" -> FloatingActionButton(onClick = { showAddContingent = true }, modifier = Modifier.testTag("admin_add_contingent")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Contingent")
                }
                "Dev & Staff" -> FloatingActionButton(onClick = { showAddStaff = true }, modifier = Modifier.testTag("admin_add_staff")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Staff")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.size) { index ->
                    val label = tabs[index]
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }

            when (activeTab) {
                "Events" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(events, key = { it.id }) { ev ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Day ${ev.day} • ${ev.startTime} • ${ev.category}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { managingScheduleEvent = ev },
                                            modifier = Modifier.testTag("admin_manage_performers_${ev.id}")
                                        ) {
                                            Icon(Icons.Rounded.Schedule, contentDescription = "Manage performers schedule")
                                        }
                                        IconButton(onClick = { editingEvent = ev }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit event")
                                        }
                                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete event")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Venues" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(venues, key = { it.id }) { venue ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(venue.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Pin: (${String.format(Locale.US, "%.2f", venue.mapX)}, ${String.format(Locale.US, "%.2f", venue.mapY)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        LiveStatusBadge(status = venue.liveStatus)
                                        IconButton(
                                            onClick = { editingVenue = venue },
                                            modifier = Modifier.testTag("admin_edit_venue_${venue.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit venue and pin")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("Open", "In Progress", "Crowded", "Closed")) { status ->
                                            FilterChip(
                                                selected = venue.liveStatus == status,
                                                onClick = { onSetVenueStatus(venue, status) },
                                                label = { Text(status) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Notices" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notices, key = { it.id }) { notice ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("[${notice.type.uppercase()}] ${notice.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(notice.body, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                    }
                                    if (canDeleteNotices) {
                                        IconButton(onClick = { onDeleteNotice(notice.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete notice")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Contingents" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(contingents, key = { it.id }) { c ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.universityName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${c.state} • ${c.contactPerson}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteContingent(c.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete contingent")
                                    }
                                }
                            }
                        }
                    }
                }

                "Import Data" -> {
                    ImportDataTab(
                        importUiState = importUiState,
                        importBatches = importBatches,
                        onSelectMode = onSelectImportMode,
                        onLoadFile = onLoadImportFile,
                        onUpdateRegistrationColumn = onUpdateRegistrationColumn,
                        onUpdateScheduleColumn = onUpdateScheduleColumn,
                        onCommitImport = onCommitImport,
                        onUndoLastImport = onUndoLastImport
                    )
                }

                "Participants" -> {
                    var participantQuery by remember { mutableStateOf("") }
                    val filteredParticipants = remember(participantsList, participantQuery) {
                        val q = participantQuery.trim().lowercase()
                        if (q.isEmpty()) participantsList
                        else participantsList.filter {
                            it.name.lowercase().contains(q) ||
                                it.university.lowercase().contains(q) ||
                                it.event.lowercase().contains(q)
                        }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Private Staff View (${participantsList.size} registered participants). Contact information is never exposed to public screens.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = participantQuery,
                                onValueChange = { participantQuery = it },
                                placeholder = { Text("Filter participants, university, or event") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        items(filteredParticipants, key = { it.id }) { p ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${p.name} (Team: ${p.teamSize})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${p.university} • ${p.event}", style = MaterialTheme.typography.bodySmall)
                                    if (p.phone.isNotBlank() || p.email.isNotBlank()) {
                                        Text(
                                            text = listOfNotNull(p.phone.takeIf { it.isNotBlank() }, p.email.takeIf { it.isNotBlank() }).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "Dev & Staff" -> {
                    var maintenanceChecked by remember(appConfig.maintenanceMode) { mutableStateOf(appConfig.maintenanceMode) }
                    var bannerText by remember(appConfig.bannerMessage) { mutableStateOf(appConfig.bannerMessage) }
                    var minVersionText by remember(appConfig.minSupportedVersionCode) {
                        mutableStateOf(appConfig.minSupportedVersionCode.toString())
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Festival Counts & Config", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Events: ${events.size} • Venues: ${venues.size} • Notices: ${notices.size} • Contingents: ${contingents.size} • Participants: ${participantsList.size}")
                                    if (BuildConfig.DEBUG) {
                                        Button(onClick = onSeedCloud, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Sync Sample Spandan Data to Firestore")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall)
                                        Switch(
                                            checked = maintenanceChecked,
                                            onCheckedChange = {
                                                maintenanceChecked = it
                                                onUpdateAppConfig(
                                                    it,
                                                    bannerText,
                                                    minVersionText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                                )
                                            }
                                        )
                                    }
                                    OutlinedTextField(
                                        value = bannerText,
                                        onValueChange = { bannerText = it },
                                        label = { Text("Maintenance Banner Message") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = minVersionText,
                                        onValueChange = { minVersionText = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Minimum Supported Version Code (current=${BuildConfig.VERSION_CODE})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateAppConfig(
                                                maintenanceChecked,
                                                bannerText,
                                                minVersionText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Save App Config")
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Password Reset Policy: ${stringResource(R.string.ask_dev_reset_hint)} (admin/reset_password.js). Passwords cannot be viewed or reset from the app.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        item {
                            Text("Staff Accounts (${staffList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        items(staffList, key = { it.id }) { member ->
                            val isSelf = member.id == authSession.uid
                            val isLastActiveDev = member.role.equals("developer", ignoreCase = true) &&
                                !member.disabled &&
                                activeDeveloperCount <= 1
                            val lastLoginText = member.lastLoginAt?.toDate()?.let { dateFormatter.format(it) } ?: "Never"
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${member.displayName} (${member.userId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Role: ${member.role} • Disabled: ${member.disabled}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "Last login: $lastLoginText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingStaff = member }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit staff")
                                        }
                                        if (!isSelf && !isLastActiveDev) {
                                            IconButton(onClick = { onDeleteStaffMember(member.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete staff")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Audit Log" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(auditLogs, key = { it.id }) { entry ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(entry.action, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("Target: ${entry.targetPath}", style = MaterialTheme.typography.bodySmall)
                                    if (!entry.details.isNullOrBlank()) {
                                        Text(entry.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("Actor UID: ${entry.actorUid}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEvent || editingEvent != null) {
        EventEditorDialog(
            initial = editingEvent,
            venues = venues,
            onDismiss = {
                showAddEvent = false
                editingEvent = null
            },
            onSave = { ev ->
                onSaveEvent(ev)
                showAddEvent = false
                editingEvent = null
            }
        )
    }

    managingScheduleEvent?.let { targetEvent ->
        val performers by observePerformers(targetEvent.id).collectAsStateWithLifecycle(initialValue = emptyList())
        PerformerScheduleManagerDialog(
            event = targetEvent,
            performers = performers,
            onDismiss = { managingScheduleEvent = null },
            onSavePerformer = { p -> onSavePerformer(targetEvent.id, p) },
            onDeletePerformer = { pid -> onDeletePerformer(targetEvent.id, pid) },
            onReorderPerformers = { ordered -> onReorderPerformers(targetEvent.id, ordered) }
        )
    }

    if (showAddVenue || editingVenue != null) {
        VenueEditorDialog(
            initial = editingVenue,
            onDismiss = {
                showAddVenue = false
                editingVenue = null
            },
            onSave = { venue ->
                onSaveVenue(venue)
                showAddVenue = false
                editingVenue = null
            }
        )
    }

    if (showNoticeDialog) {
        NoticeComposerDialog(
            events = events,
            onDismiss = { showNoticeDialog = false },
            onPublish = { notice, _ ->
                onPostNotice(notice)
                showNoticeDialog = false
            }
        )
    }

    if (showAddContingent) {
        ContingentEditorDialog(
            onDismiss = { showAddContingent = false },
            onSave = { c ->
                onSaveContingent(c)
                showAddContingent = false
            }
        )
    }

    if (showAddStaff || editingStaff != null) {
        StaffEditorDialog(
            initial = editingStaff,
            currentUid = authSession.uid,
            activeDeveloperCount = activeDeveloperCount,
            onDismiss = {
                showAddStaff = false
                editingStaff = null
            },
            onSave = { s ->
                onSaveStaffMember(s)
                showAddStaff = false
                editingStaff = null
            }
        )
    }
}
