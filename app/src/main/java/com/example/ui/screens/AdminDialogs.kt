package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.Add
import androidx.compose.material.icons.sharp.ArrowDownward
import androidx.compose.material.icons.sharp.ArrowUpward
import androidx.compose.material.icons.sharp.Delete
import androidx.compose.material.icons.sharp.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.Contingent
import com.example.data.model.FestEvent
import com.example.data.model.Notice
import com.example.data.model.Performer
import com.example.data.model.StaffMember
import com.example.data.model.Venue
import com.example.data.repository.SupabaseRestClient
import com.example.ui.components.BhuCampusMapWithPin
import com.example.ui.components.FestCard
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import java.util.Locale

@Composable
fun EventEditorDialog(
    initial: FestEvent?,
    venues: List<Venue>,
    onDismiss: () -> Unit,
    onSave: (FestEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Music") }
    var dayText by remember { mutableStateOf((initial?.day ?: 1).toString()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "10:00 AM") }
    var durationText by remember { mutableStateOf((initial?.durationMin ?: 90).toString()) }
    var venueId by remember { mutableStateOf(initial?.venueId ?: venues.firstOrNull()?.id.orEmpty()) }
    var rules by remember { mutableStateOf(initial?.rules.orEmpty()) }
    var judging by remember { mutableStateOf(initial?.judgingCriteria.orEmpty()) }
    var coordName by remember { mutableStateOf(initial?.coordinatorName.orEmpty()) }
    var coordPhone by remember { mutableStateOf(initial?.coordinatorPhone.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text(if (initial == null) "Add Event" else "Edit Event") },
        text = {
            Column(
                modifier = Modifier
                    .height(400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, shape = FestDimens.CardShape)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("About this event") },
                    minLines = 2,
                    shape = FestDimens.CardShape
                )
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("Music", "Dance", "Theatre").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("Literary", "Fine Arts").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    OutlinedTextField(value = dayText, onValueChange = { dayText = it }, label = { Text("Day (1-4)") }, shape = FestDimens.CardShape, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durationText, onValueChange = { durationText = it }, label = { Text("Duration (m)") }, shape = FestDimens.CardShape, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time (e.g. 10:00 AM)") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = venueId, onValueChange = { venueId = it }, label = { Text("Venue ID") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, minLines = 2, shape = FestDimens.CardShape)
                OutlinedTextField(value = judging, onValueChange = { judging = it }, label = { Text("Judging Criteria") }, minLines = 2, shape = FestDimens.CardShape)
                OutlinedTextField(value = coordName, onValueChange = { coordName = it }, label = { Text("Coordinator Name") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = coordPhone, onValueChange = { coordPhone = it }, label = { Text("Coordinator Phone") }, shape = FestDimens.CardShape)
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && venueId.isNotBlank() && rules.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: FestEvent()).copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            day = dayText.toIntOrNull()?.coerceIn(1, 10) ?: 1,
                            startTime = startTime.trim(),
                            durationMin = durationText.toIntOrNull()?.coerceIn(10, 600) ?: 60,
                            venueId = venueId.trim(),
                            rules = rules.trim(),
                            judgingCriteria = judging.ifBlank { "Standard AIU rubric" },
                            coordinatorName = coordName.ifBlank { "" },
                            coordinatorPhone = coordPhone.ifBlank { "" }
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PerformerScheduleManagerDialog(
    event: FestEvent,
    performers: List<Performer>,
    onDismiss: () -> Unit,
    onSavePerformer: (Performer) -> Unit,
    onDeletePerformer: (String) -> Unit,
    onReorderPerformers: (List<Performer>) -> Unit
) {
    val sorted = remember(performers) { performers.sortedBy { it.order } }
    var editingPerformer by remember { mutableStateOf<Performer?>(null) }
    var showAddPerformer by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text("Program Schedule • ${event.title}") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(min = 180.dp, max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
            ) {
                OutlinedButton(
                    onClick = { showAddPerformer = true },
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = FestDimens.MinTouchTarget)
                        .testTag("admin_add_performer_button")
                ) {
                    Icon(Icons.Sharp.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                    Text("Add Performer / Team Slot")
                }

                if (sorted.isEmpty()) {
                    Text(
                        text = "No performer slots yet. Tap Add above to build the program schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    sorted.forEachIndexed { index, performer ->
                        FestCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Column(modifier = Modifier.padding(FestSpacing.sm), verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${performer.order} • ${performer.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${performer.university} • ${performer.startTime}–${performer.endTime}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            enabled = index > 0,
                                            onClick = {
                                                val mutable = sorted.toMutableList()
                                                val moved = mutable.removeAt(index)
                                                mutable.add(index - 1, moved)
                                                onReorderPerformers(mutable)
                                            }
                                        ) {
                                            Icon(Icons.Sharp.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            enabled = index < sorted.lastIndex,
                                            onClick = {
                                                val mutable = sorted.toMutableList()
                                                val moved = mutable.removeAt(index)
                                                mutable.add(index + 1, moved)
                                                onReorderPerformers(mutable)
                                            }
                                        ) {
                                            Icon(Icons.Sharp.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { editingPerformer = performer }) {
                                            Icon(Icons.Sharp.Edit, contentDescription = "Edit performer", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeletePerformer(performer.id) }) {
                                            Icon(Icons.Sharp.Delete, contentDescription = "Delete performer", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                                    listOf(
                                        "upcoming" to "Upcoming",
                                        "live" to "Performing now",
                                        "done" to "Done"
                                    ).forEach { (wire, label) ->
                                        FilterChip(
                                            selected = performer.status.equals(wire, ignoreCase = true),
                                            onClick = { onSavePerformer(performer.copy(status = wire)) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )

    if (showAddPerformer || editingPerformer != null) {
        PerformerEditorDialog(
            initial = editingPerformer,
            defaultOrder = (sorted.maxOfOrNull { it.order } ?: 0) + 1,
            onDismiss = {
                showAddPerformer = false
                editingPerformer = null
            },
            onSave = { saved ->
                onSavePerformer(saved)
                showAddPerformer = false
                editingPerformer = null
            }
        )
    }
}

@Composable
private fun PerformerEditorDialog(
    initial: Performer?,
    defaultOrder: Int,
    onDismiss: () -> Unit,
    onSave: (Performer) -> Unit
) {
    var orderText by remember { mutableStateOf((initial?.order ?: defaultOrder).toString()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var university by remember { mutableStateOf(initial?.university.orEmpty()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "10:00 AM") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:15 AM") }
    var status by remember { mutableStateOf(initial?.status ?: "upcoming") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text(if (initial == null) "Add Performer" else "Edit Performer") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                OutlinedTextField(value = orderText, onValueChange = { orderText = it }, label = { Text("Order #") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Performer / Team Name") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = university, onValueChange = { university = it }, label = { Text("University") }, shape = FestDimens.CardShape)
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, shape = FestDimens.CardShape, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, shape = FestDimens.CardShape, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("upcoming" to "Upcoming", "live" to "Live", "done" to "Done").forEach { (wire, label) ->
                        FilterChip(selected = status == wire, onClick = { status = wire }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && university.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: Performer()).copy(
                            order = orderText.toIntOrNull()?.coerceAtLeast(1) ?: defaultOrder,
                            name = name.trim(),
                            university = university.trim(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            status = status,
                            notes = initial?.notes.orEmpty()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VenueEditorDialog(
    initial: Venue?,
    onDismiss: () -> Unit,
    onSave: (Venue) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var capacityText by remember {
        mutableStateOf(initial?.capacity?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var liveStatus by remember { mutableStateOf(initial?.liveStatus ?: "Open") }
    var coordinatorName by remember { mutableStateOf(initial?.coordinatorName.orEmpty()) }
    var latText by remember { mutableStateOf((initial?.lat ?: 25.2677).toString()) }
    var lngText by remember { mutableStateOf((initial?.lng ?: 82.9913).toString()) }
    var howToReach by remember { mutableStateOf(initial?.howToReach.orEmpty()) }
    val mapX = initial?.mapX ?: 0.5
    val mapY = initial?.mapY ?: 0.5

    val nameError = if (name.isBlank()) "Venue name is required" else null
    val capacityInt = capacityText.trim().toIntOrNull()
    val capacityError = if (capacityText.isNotBlank() && (capacityInt == null || capacityInt < 0)) {
        "Enter a whole number >= 0"
    } else null
    val latVal = latText.trim().toDoubleOrNull()
    val latError = if (latVal == null || latVal !in -90.0..90.0) "-90 to 90" else null
    val lngVal = lngText.trim().toDoubleOrNull()
    val lngError = if (lngVal == null || lngVal !in -180.0..180.0) "-180 to 180" else null
    val isValid = nameError == null && capacityError == null && latError == null && lngError == null

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text(if (initial == null) "Add Venue" else "Edit Venue") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Venue Name") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Optional venue description") },
                    minLines = 2,
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = coordinatorName,
                    onValueChange = { coordinatorName = it },
                    label = { Text("Venue Coordinator Name") },
                    placeholder = { Text("Optional coordinator name") },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacityText,
                    onValueChange = { capacityText = it },
                    label = { Text("Capacity") },
                    placeholder = { Text("e.g. 500") },
                    isError = capacityError != null,
                    supportingText = capacityError?.let { msg -> { Text(msg) } },
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    listOf("Open", "In Progress", "Crowded", "Closed").forEach { s ->
                        FilterChip(
                            selected = liveStatus == s,
                            onClick = { liveStatus = s },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFF7941D),
                                selectedLabelColor = Color(0xFF3A1A1A)
                            ),
                            label = { Text(s, maxLines = 1) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        isError = latError != null,
                        supportingText = latError?.let { msg -> { Text(msg) } },
                        shape = FestDimens.CardShape,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        isError = lngError != null,
                        supportingText = lngError?.let { msg -> { Text(msg) } },
                        shape = FestDimens.CardShape,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = howToReach,
                    onValueChange = { howToReach = it },
                    label = { Text("How to reach") },
                    minLines = 2,
                    shape = FestDimens.CardShape,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF7941D),
                    contentColor = Color(0xFF3A1A1A)
                ),
                onClick = {
                    onSave(
                        (initial ?: Venue()).copy(
                            name = name.trim(),
                            description = description.trim(),
                            capacity = capacityInt ?: 0,
                            liveStatus = liveStatus,
                            coordinatorName = coordinatorName.trim(),
                            lat = latVal ?: 25.2677,
                            lng = lngVal ?: 82.9913,
                            howToReach = howToReach.trim(),
                            mapX = mapX.coerceIn(0.0, 1.0),
                            mapY = mapY.coerceIn(0.0, 1.0)
                        )
                    )
                }
            ) { Text("Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoticeComposerDialog(
    events: List<FestEvent>,
    onDismiss: () -> Unit,
    onPublish: (Notice, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("general") }
    var audience by remember { mutableStateOf("all") }
    var eventId by remember { mutableStateOf(events.firstOrNull()?.id.orEmpty()) }
    var pinned by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text("Publish Notice / Push Alert") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body") }, minLines = 3, shape = FestDimens.CardShape)
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("general", "event", "alert").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.uppercase()) })
                    }
                }
                Text("Push Audience Topic:")
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("all", "event", "contingent").forEach { a ->
                        FilterChip(selected = audience == a, onClick = { audience = a }, label = { Text(a) })
                    }
                }
                if (type == "event" || audience == "event") {
                    OutlinedTextField(value = eventId, onValueChange = { eventId = it }, label = { Text("Linked Event ID") }, shape = FestDimens.CardShape)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                    Text("Pin to top of Notice Board")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().length >= 2 && body.trim().length >= 2,
                onClick = {
                    onPublish(
                        Notice(
                            title = title,
                            body = body,
                            type = type,
                            eventId = if (type == "event") eventId.takeIf { it.isNotBlank() } else null,
                            pinned = pinned
                        ),
                        audience
                    )
                }
            ) { Text("Publish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ContingentEditorDialog(
    onDismiss: () -> Unit,
    onSave: (Contingent) -> Unit
) {
    var university by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text("Add Contingent") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                OutlinedTextField(value = university, onValueChange = { university = it }, label = { Text("University Name") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, shape = FestDimens.CardShape)
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Person & Phone") }, shape = FestDimens.CardShape)
            }
        },
        confirmButton = {
            TextButton(
                enabled = university.isNotBlank() && state.isNotBlank() && contact.isNotBlank(),
                onClick = {
                    onSave(Contingent(universityName = university, state = state, contactPerson = contact))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffEditorDialog(
    initial: StaffMember?,
    currentUid: String,
    activeDeveloperCount: Int,
    onDismiss: () -> Unit,
    onSave: (StaffMember) -> Unit,
    onCreateStaff: ((userId: String, displayName: String, password: String, role: String) -> Unit)? = null
) {
    var uid by remember { mutableStateOf(initial?.id.orEmpty()) }
    var userId by remember { mutableStateOf(initial?.userId.orEmpty()) }
    var displayName by remember { mutableStateOf(initial?.displayName.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(initial?.role ?: "organiser") }
    var disabled by remember { mutableStateOf(initial?.disabled ?: false) }

    val usePasswordCreate = initial == null && onCreateStaff != null && SupabaseRestClient.isConfigured
    val isSelf = initial != null && initial.id == currentUid
    val isOnlyActiveDeveloper = initial != null &&
        com.example.data.model.StaffRole.fromWire(initial.role).isSuperAdmin() &&
        !initial.disabled &&
        activeDeveloperCount <= 1

    val wouldRemoveLastDeveloper = isOnlyActiveDeveloper && (!com.example.data.model.StaffRole.fromWire(role).isSuperAdmin() || disabled)
    val wouldSelfDemoteOrDisable = isSelf && (!com.example.data.model.StaffRole.fromWire(role).isSuperAdmin() || disabled)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = {
            Text(
                if (usePasswordCreate) "Create Staff Account"
                else if (initial == null) "Register Staff Profile"
                else "Edit Staff Role & Status"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                OutlinedTextField(
                    value = userId,
                    onValueChange = { userId = it.lowercase() },
                    label = { Text("Staff User ID (before @)") },
                    supportingText = { Text("${userId.trim().lowercase().substringBefore("@")}@aiuBHU.internal") },
                    enabled = initial == null || !SupabaseRestClient.isConfigured,
                    shape = FestDimens.CardShape
                )
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, shape = FestDimens.CardShape)
                if (usePasswordCreate) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Initial Password (min 8 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = FestDimens.CardShape
                    )
                } else if (initial == null) {
                    OutlinedTextField(
                        value = uid,
                        onValueChange = { uid = it },
                        label = { Text("Auth UID") },
                        shape = FestDimens.CardShape
                    )
                }

                Text("Role (enforced in backend)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("official", "organiser", "super_admin", "developer").forEach { r ->
                        FilterChip(
                            selected = role == r,
                            enabled = !isSelf && !(isOnlyActiveDeveloper && !com.example.data.model.StaffRole.fromWire(r).isSuperAdmin()),
                            onClick = { role = r },
                            label = {
                                Text(
                                    if (r == "developer") "Super Admin (Dev)"
                                    else com.example.data.model.StaffRole.displayName(r)
                                )
                            }
                        )
                    }
                }
                if (!usePasswordCreate) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = disabled,
                            enabled = !isSelf && !isOnlyActiveDeveloper,
                            onCheckedChange = { disabled = it }
                        )
                        Text("Account Disabled")
                    }
                }
                if (isSelf) {
                    Text(
                        text = "You cannot demote or disable your own developer account.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (isOnlyActiveDeveloper) {
                    Text(
                        text = "Last active developer cannot be demoted or disabled.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = if (usePasswordCreate) "Staff members can change their password anytime after login."
                    else "Need a password reset? Ask the dev team to run the reset script.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = userId.trim().length >= 2 &&
                    displayName.trim().length >= 2 &&
                    (initial != null || if (usePasswordCreate) password.length >= 8 else uid.trim().isNotBlank()) &&
                    !wouldRemoveLastDeveloper &&
                    !wouldSelfDemoteOrDisable,
                onClick = {
                    val normalizedId = userId.trim().lowercase().substringBefore("@")
                    if (usePasswordCreate) {
                        onCreateStaff?.invoke(normalizedId, displayName.trim(), password, role)
                    } else {
                        onSave(
                            (initial ?: StaffMember()).copy(
                                id = initial?.id ?: uid.trim(),
                                userId = normalizedId,
                                displayName = displayName.trim(),
                                email = "$normalizedId@aiuBHU.internal",
                                role = role,
                                disabled = disabled
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ResetStaffPasswordDialog(
    target: StaffMember,
    onDismiss: () -> Unit,
    onReset: (staffId: String, newPassword: String) -> Unit
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val tooShort = newPassword.isNotEmpty() && newPassword.length < 8
    val mismatch = confirmPassword.isNotEmpty() && newPassword != confirmPassword
    val canSubmit = newPassword.length >= 8 && newPassword == confirmPassword

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = FestDimens.CardShape,
        title = { Text("Reset Admin Password") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                Text(
                    text = "Account: ${target.displayName} (${target.userId})",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Temporary Password (min 8 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = tooShort,
                    singleLine = true,
                    shape = FestDimens.CardShape
                )
                if (tooShort) {
                    Text(
                        text = "Password must be at least 8 characters.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = mismatch,
                    singleLine = true,
                    shape = FestDimens.CardShape
                )
                if (mismatch) {
                    Text(
                        text = "Passwords do not match.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = "Active sessions for this account will be signed out and they will be asked to choose a new password on next sign-in.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSubmit,
                onClick = { onReset(target.id, newPassword) }
            ) { Text("Reset Password") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
