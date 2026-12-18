package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.automirrored.sharp.Logout
import androidx.compose.material.icons.sharp.Add
import androidx.compose.material.icons.sharp.CloudUpload
import androidx.compose.material.icons.sharp.Delete
import androidx.compose.material.icons.sharp.Edit
import androidx.compose.material.icons.sharp.LockReset
import androidx.compose.material.icons.sharp.NotificationsActive
import androidx.compose.material.icons.sharp.Schedule
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.model.GalleryItem
import com.example.data.model.ImportBatchRecord
import com.example.data.model.Notice
import com.example.data.model.ParticipantRecord
import com.example.data.model.Performer
import com.example.data.model.RoleGuard
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.Venue
import com.example.ui.components.FestCard
import com.example.ui.components.LiveStatusBadge
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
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
    onSeedCloud: () -> Unit,
    onLogOut: () -> Unit = {},
    onCreateStaffAccount: ((String, String, String, String) -> Unit)? = null,
    onResetStaffPassword: ((String, String) -> Unit)? = null,
    galleryState: UiState<List<GalleryItem>> = UiState.Success(emptyList()),
    driveGalleryUrl: String = "",
    onSaveDriveDriveUrl: (String) -> Unit = {},
    onUploadGalleryToDrive: (Uri, Int, String, Boolean) -> Unit = { _, _, _, _ -> },
    onSyncGalleryFromDrive: () -> Unit = {},
    onDeleteGalleryImage: (String) -> Unit = {}
) {
    val authSession = staffSession as? StaffSessionState.Authenticated
    if (authSession == null || !RoleGuard.canAccessAdmin(authSession.role, authSession.staff.disabled)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.tile_admin)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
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
                            Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(FestSpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Sharp.LockReset, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                Text(stringResource(R.string.set_new_password_desc), style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(FestSpacing.md))
                Button(
                    onClick = onOpenPasswordChange,
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag("admin_goto_set_password")
                ) {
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
            add("Gallery")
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
    var resettingStaff by remember { mutableStateOf<StaffMember?>(null) }
    var deletingStaffConfirm by remember { mutableStateOf<StaffMember?>(null) }
    var showAddStaff by remember { mutableStateOf(false) }
    var showGalleryUploadDialog by remember { mutableStateOf(false) }
    var driveUrlInput by remember { mutableStateOf("") }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val venues = (venuesState as? UiState.Success)?.data.orEmpty()
    val notices = (noticesState as? UiState.Success)?.data.orEmpty()
    val contingents = (contingentsState as? UiState.Success)?.data.orEmpty()

    val activeDeveloperCount = remember(staffList) {
        staffList.count { StaffRole.fromWire(it.role).isSuperAdmin() && !it.disabled }
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        Text(
                            text = stringResource(R.string.tile_admin),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = authSession.role.wireValue.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back")) {
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showLogoutConfirmDialog = true },
                        modifier = Modifier
                            .heightIn(min = FestDimens.MinTouchTarget)
                            .testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Sharp.Logout,
                            contentDescription = stringResource(R.string.logout_button),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                        Text(stringResource(R.string.logout_button))
                    }
                }
            )
        },
        floatingActionButton = {
            when (activeTab) {
                "Events" -> FloatingActionButton(
                    onClick = { showAddEvent = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_add_event")
                ) {
                    Icon(Icons.Sharp.Add, contentDescription = "Add Event")
                }
                "Venues" -> FloatingActionButton(
                    onClick = { showAddVenue = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_add_venue")
                ) {
                    Icon(Icons.Sharp.Add, contentDescription = "Add Venue")
                }
                "Notices" -> FloatingActionButton(
                    onClick = { showNoticeDialog = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_add_notice")
                ) {
                    Icon(Icons.Sharp.NotificationsActive, contentDescription = "Publish Notice")
                }
                "Contingents" -> FloatingActionButton(
                    onClick = { showAddContingent = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_add_contingent")
                ) {
                    Icon(Icons.Sharp.Add, contentDescription = "Add Contingent")
                }
                "Dev & Staff" -> FloatingActionButton(
                    onClick = { showAddStaff = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_add_staff")
                ) {
                    Icon(Icons.Sharp.Add, contentDescription = "Add Staff")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                edgePadding = FestSpacing.md
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase().replace(" ", "_")}")
                    )
                }
            }

            when (activeTab) {
                "Events" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = FestSpacing.md, end = FestSpacing.md, top = FestSpacing.md, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        if (events.isEmpty()) {
                            item {
                                Text(
                                    text = "No events yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(FestSpacing.md)
                                )
                            }
                        }
                        items(events, key = { it.id }) { ev ->
                            FestCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        val sched = if (ev.day > 0) "Day ${ev.day} • ${ev.startTime}" else "Schedule: TBA"
                                        Text("$sched • ${ev.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { managingScheduleEvent = ev },
                                            modifier = Modifier.testTag("admin_manage_performers_${ev.id}")
                                        ) {
                                            Icon(Icons.Sharp.Schedule, contentDescription = "Manage performers schedule")
                                        }
                                        IconButton(onClick = { editingEvent = ev }) {
                                            Icon(Icons.Sharp.Edit, contentDescription = "Edit event")
                                        }
                                        IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                            Icon(Icons.Sharp.Delete, contentDescription = "Delete event")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Venues" -> {
                    val isVenuesLoading = venuesState is UiState.Loading
                    LazyColumn(
                        contentPadding = PaddingValues(start = FestSpacing.md, end = FestSpacing.md, top = FestSpacing.md, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        if (isVenuesLoading) {
                            items(3) {
                                FestCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(FestSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.6f)
                                                .height(18.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(32.dp)
                                        )
                                    }
                                }
                            }
                        } else if (venues.isEmpty()) {
                            item {
                                Text(
                                    text = "No venues yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(FestSpacing.md)
                                )
                            }
                        }
                        items(venues, key = { it.id }) { venue ->
                            FestCard {
                                Column(modifier = Modifier.padding(FestSpacing.md)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = venue.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        LiveStatusBadge(status = venue.liveStatus)
                                        IconButton(
                                            onClick = { editingVenue = venue },
                                            modifier = Modifier.testTag("admin_edit_venue_${venue.id}")
                                        ) {
                                            Icon(Icons.Sharp.Edit, contentDescription = "Edit venue")
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(FestSpacing.xs))
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                    ) {
                                        listOf("Open", "In Progress", "Crowded", "Closed").forEach { status ->
                                            FilterChip(
                                                selected = venue.liveStatus == status,
                                                onClick = { onSetVenueStatus(venue, status) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color(0xFFF7941D),
                                                    selectedLabelColor = Color(0xFF3A1A1A)
                                                ),
                                                label = { Text(status, maxLines = 1) }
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
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        items(notices, key = { it.id }) { notice ->
                            FestCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("[${notice.type.uppercase()}] ${notice.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(notice.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (canDeleteNotices) {
                                        IconButton(onClick = { onDeleteNotice(notice.id) }) {
                                            Icon(Icons.Sharp.Delete, contentDescription = "Delete notice")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "Contingents" -> {
                    LazyColumn(
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        items(contingents, key = { it.id }) { c ->
                            FestCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(c.universityName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${c.state} • ${c.contactPerson}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteContingent(c.id) }) {
                                        Icon(Icons.Sharp.Delete, contentDescription = "Delete contingent")
                                    }
                                }
                            }
                        }
                    }
                }

                "Gallery" -> {
                    val galleryItems = (galleryState as? UiState.Success)?.data.orEmpty()
                    LazyColumn(
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        item {
                            FestCard {
                                Column(
                                    modifier = Modifier.padding(FestSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                ) {
                                    Text(
                                        text = "Google Drive Gallery Integration",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isDeveloper) {
                                        Text(
                                            text = if (driveGalleryUrl.isNotBlank()) {
                                                "Google Drive is connected. Enter a new Web App URL only if you want to replace it."
                                            } else {
                                                "Google Drive is not configured yet. Paste your Apps Script Web App URL to connect."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        OutlinedTextField(
                                            value = driveUrlInput,
                                            onValueChange = { driveUrlInput = it },
                                            label = { Text("New Google Drive Web App URL") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                                        if (isDeveloper) {
                                            OutlinedButton(
                                                enabled = driveUrlInput.isNotBlank(),
                                                onClick = {
                                                    onSaveDriveDriveUrl(driveUrlInput)
                                                    driveUrlInput = ""
                                                }
                                            ) {
                                                Text("Save URL")
                                            }
                                        }
                                        Button(onClick = { showGalleryUploadDialog = true }) {
                                            Text("Upload to Drive")
                                        }
                                    }
                                    OutlinedButton(
                                        enabled = driveGalleryUrl.isNotBlank(),
                                        onClick = onSyncGalleryFromDrive,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Sync Images from Google Drive")
                                    }
                                }
                            }
                        }
                        items(galleryItems, key = { it.id }) { g ->
                            FestCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RemoteOrLocalGalleryImage(
                                            imageKey = g.imageKey,
                                            contentDescription = g.title,
                                            modifier = Modifier.size(56.dp)
                                        )
                                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                                        Column {
                                            Text(
                                                text = g.title.ifBlank { "Untitled" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Day ${g.day}" + if (g.featured) " • Featured" else "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteGalleryImage(g.id) }) {
                                        Icon(Icons.Sharp.Delete, contentDescription = "Delete gallery image")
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
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        item {
                            FestCard(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = "Private Staff View (${participantsList.size} registered participants). Contact information is never exposed to public screens.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(FestSpacing.sm)
                                )
                            }
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            OutlinedTextField(
                                value = participantQuery,
                                onValueChange = { participantQuery = it },
                                placeholder = { Text("Filter participants, university, or event") },
                                leadingIcon = { Icon(Icons.Sharp.Search, contentDescription = null) },
                                singleLine = true,
                                shape = FestDimens.CardShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        items(filteredParticipants, key = { it.id }) { p ->
                            FestCard {
                                Column(modifier = Modifier.padding(FestSpacing.md), verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)) {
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
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        item {
                            FestCard {
                                Column(modifier = Modifier.padding(FestSpacing.md), verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                                    Text("Festival Counts & Config", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Events: ${events.size} • Venues: ${venues.size} • Notices: ${notices.size} • Contingents: ${contingents.size} • Participants: ${participantsList.size}")
                                    if (BuildConfig.DEBUG) {
                                        Button(
                                            onClick = onSeedCloud,
                                            shape = FestDimens.CardShape,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = FestDimens.MinTouchTarget)
                                        ) {
                                            Icon(Icons.Sharp.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                                            Text("Sync Kashi Yuva Mahotsav Data to Firestore")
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
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = minVersionText,
                                        onValueChange = { minVersionText = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Minimum Supported Version Code (current=${BuildConfig.VERSION_CODE})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = FestDimens.CardShape,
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
                                        shape = FestDimens.CardShape,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = FestDimens.MinTouchTarget)
                                    ) {
                                        Text("Save App Config")
                                    }
                                }
                            }
                        }

                        item {
                            FestCard(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            ) {
                                Text(
                                    text = "Super Admins can create fellow admin accounts, update roles/status, reset another admin's password, or delete non-self accounts below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(FestSpacing.sm)
                                )
                            }
                        }

                        item {
                            Text("Staff Accounts (${staffList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        items(staffList, key = { it.id }) { member ->
                            val isSelf = member.id == authSession.uid
                            val isLastActiveDev = StaffRole.fromWire(member.role).isSuperAdmin() &&
                                !member.disabled &&
                                activeDeveloperCount <= 1
                            val lastLoginText = member.lastLoginAt?.toDate()?.let { dateFormatter.format(it) } ?: "Never"
                            FestCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.md),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${member.displayName} (${member.userId})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Role: ${StaffRole.displayName(member.role)} • Disabled: ${member.disabled}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            text = "Last login: $lastLoginText",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { editingStaff = member }) {
                                            Icon(Icons.Sharp.Edit, contentDescription = "Edit staff")
                                        }
                                        if (!isSelf && onResetStaffPassword != null) {
                                            IconButton(onClick = { resettingStaff = member }) {
                                                Icon(Icons.Sharp.LockReset, contentDescription = "Reset password")
                                            }
                                        }
                                        if (!isSelf && !isLastActiveDev) {
                                            IconButton(onClick = { deletingStaffConfirm = member }) {
                                                Icon(Icons.Sharp.Delete, contentDescription = "Delete staff")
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
                        contentPadding = PaddingValues(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        items(auditLogs, key = { it.id }) { entry ->
                            FestCard {
                                Column(modifier = Modifier.padding(FestSpacing.sm)) {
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
            },
            onCreateStaff = onCreateStaffAccount?.let { creator ->
                { userId, displayName, password, role ->
                    creator(userId, displayName, password, role)
                    showAddStaff = false
                    editingStaff = null
                }
            }
        )
    }

    resettingStaff?.let { targetStaff ->
        ResetStaffPasswordDialog(
            target = targetStaff,
            onDismiss = { resettingStaff = null },
            onReset = { staffId, newPassword ->
                onResetStaffPassword?.invoke(staffId, newPassword)
                resettingStaff = null
            }
        )
    }

    deletingStaffConfirm?.let { targetStaff ->
        AlertDialog(
            onDismissRequest = { deletingStaffConfirm = null },
            shape = FestDimens.CardShape,
            title = { Text("Delete Staff Account?") },
            text = {
                Text("Remove ${targetStaff.displayName} (${targetStaff.userId})? This permanently revokes their login.")
            },
            dismissButton = {
                TextButton(onClick = { deletingStaffConfirm = null }) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStaffMember(targetStaff.id)
                        deletingStaffConfirm = null
                    }
                ) {
                    Text("Delete")
                }
            }
        )
    }

    if (showGalleryUploadDialog) {
        DriveGalleryUploadDialog(
            driveUrlConfigured = driveGalleryUrl.isNotBlank(),
            onDismiss = { showGalleryUploadDialog = false },
            onUpload = { uri, day, caption, featured ->
                onUploadGalleryToDrive(uri, day, caption, featured)
                showGalleryUploadDialog = false
            }
        )
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            shape = FestDimens.CardShape,
            title = { Text(stringResource(R.string.logout_button)) },
            text = { Text(stringResource(R.string.logout_confirm_message)) },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirmDialog = false },
                    modifier = Modifier.testTag("admin_logout_cancel")
                ) {
                    Text(stringResource(R.string.cancel_button))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onLogOut()
                    },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.testTag("admin_logout_confirm")
                ) {
                    Text(stringResource(R.string.logout_button))
                }
            },
            modifier = Modifier.testTag("admin_logout_dialog")
        )
    }
}
