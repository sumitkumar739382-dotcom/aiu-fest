package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.LostAndFoundItem
import com.example.ui.components.dialPhoneNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestCardDefaults
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LostAndFoundScreen(
    driveGalleryUrl: String,
    isAdmin: Boolean = false,
    initialCachedItems: List<LostAndFoundItem> = emptyList(),
    onFetchItems: suspend () -> List<LostAndFoundItem>,
    onUploadItem: (
        uri: Uri,
        status: String,
        description: String,
        contactName: String,
        contactPhone: String,
        onDone: (LostAndFoundItem) -> Unit
    ) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(initialCachedItems) }
    var loading by remember { mutableStateOf(initialCachedItems.isEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var filterStatus by remember { mutableStateOf("All") }
    var lightboxItem by remember { mutableStateOf<LostAndFoundItem?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            if (items.isEmpty()) loading = true
            errorMsg = null
            runCatching { onFetchItems() }
                .onSuccess { items = it }
                .onFailure { if (items.isEmpty()) errorMsg = it.localizedMessage ?: "Failed to load Lost & Found items" }
            loading = false
        }
    }

    LaunchedEffect(driveGalleryUrl) {
        reload()
    }

    val filtered = remember(items, filterStatus, isAdmin) {
        val visible = if (isAdmin) items else items.filter { !it.status.equals("Found", ignoreCase = true) }
        if (!isAdmin || filterStatus == "All") visible
        else visible.filter { it.status.equals(filterStatus, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lost & Found") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                },
                actions = {
                    IconButton(onClick = { reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                    }
                    TextButton(onClick = { showUploadDialog = true }) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Report")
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
            if (isAdmin) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                        items(listOf("All", "Lost", "Found")) { tab ->
                            FilterChip(
                                selected = filterStatus == tab,
                                onClick = { filterStatus = tab },
                                label = { Text(tab) }
                            )
                        }
                    }
                }
            }

            if (loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = FestSpacing.lg),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (errorMsg != null) {
                item {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = FestSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(FestSpacing.xs))
                        Text(
                            text = "No Lost & Found items reported yet. Tap Report to upload a photo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.fileId.ifBlank { it.imageUrl } }) { item ->
                    val isFound = item.status.equals("Found", ignoreCase = true)
                    Card(
                        shape = FestDimens.CardShape,
                        colors = FestCardDefaults.colors(),
                        elevation = FestCardDefaults.elevation(),
                        border = FestCardDefaults.border(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { lightboxItem = item }
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                            ) {
                                RemoteOrLocalGalleryImage(
                                    imageKey = item.imageUrl,
                                    contentDescription = item.description,
                                    modifier = Modifier.fillMaxSize(),
                                    useThumbnail = true
                                )
                                Surface(
                                    color = if (isFound) BhuSaffronDeep else AlertCrimson,
                                    shape = FestDimens.PillShape,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(FestSpacing.sm)
                                ) {
                                    Text(
                                        text = item.status.ifBlank { "Lost" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(FestSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                            ) {
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.contactName.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = item.contactName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (item.contactPhone.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            dialPhoneNumber(context, item.contactPhone, onError = onShowMessage)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = item.contactPhone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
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

    val active = lightboxItem
    if (active != null) {
        Dialog(onDismissRequest = { lightboxItem = null }) {
            Card(
                shape = FestDimens.CardShape,
                colors = FestCardDefaults.colors(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(FestSpacing.md)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (active.status.equals("Found", ignoreCase = true)) BhuSaffronDeep else AlertCrimson,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = active.status.ifBlank { "Lost" },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                            )
                        }
                        IconButton(onClick = { lightboxItem = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                    Spacer(modifier = Modifier.height(FestSpacing.xs))
                    RemoteOrLocalGalleryImage(
                        imageKey = active.imageUrl,
                        contentDescription = active.description,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                    Spacer(modifier = Modifier.height(FestSpacing.sm))
                    Text(
                        text = active.description,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (active.contactName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(FestSpacing.xxs))
                        Text("Contact: ${active.contactName}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (active.contactPhone.isNotBlank()) {
                        Spacer(modifier = Modifier.height(FestSpacing.sm))
                        Button(
                            onClick = { dialPhoneNumber(context, active.contactPhone, onError = onShowMessage) },
                            shape = FestDimens.PillShape
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call ${active.contactPhone}")
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        LostAndFoundUploadDialog(
            driveUrlConfigured = driveGalleryUrl.isNotBlank(),
            onDismiss = { showUploadDialog = false },
            onUpload = { uri, status, description, contactName, contactPhone ->
                onUploadItem(uri, status, description, contactName, contactPhone) { created ->
                    if (isAdmin || !created.status.equals("Found", ignoreCase = true)) {
                        items = listOf(created) + items
                    } else {
                        onShowMessage("Found item reported! Only festival admins can view found items.")
                    }
                }
                showUploadDialog = false
            }
        )
    }
}

@Composable
private fun LostAndFoundUploadDialog(
    driveUrlConfigured: Boolean,
    onDismiss: () -> Unit,
    onUpload: (uri: Uri, status: String, description: String, contactName: String, contactPhone: String) -> Unit
) {
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("Lost") }
    var description by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) selectedUri = uri
    }

    val canSubmit = driveUrlConfigured &&
        selectedUri != null &&
        description.isNotBlank() &&
        contactName.isNotBlank() &&
        contactPhone.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Lost & Found Item", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    listOf("Lost", "Found").forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(s) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (selectedUri != null) "Photo selected (tap to change)" else "Choose Photo *")
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Mandatory) *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Contact Name (Mandatory) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Contact Phone / Details (Mandatory) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                onClick = {
                    val uri = selectedUri ?: return@Button
                    onUpload(uri, status, description, contactName, contactPhone)
                }
            ) {
                Text("Upload")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
