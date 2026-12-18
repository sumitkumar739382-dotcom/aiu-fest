package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.GalleryItem
import com.example.ui.components.ArtworkSlot
import com.example.ui.components.FestArtwork
import com.example.ui.components.StateContainer
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestCardDefaults
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

fun galleryDrawableForKey(imageKey: String): Int = when (imageKey.trim().lowercase()) {
    "cultural_music" -> FestArtwork.drawableForSlot(ArtworkSlot.CATEGORY_MUSIC)
    "theatre_arts" -> FestArtwork.drawableForSlot(ArtworkSlot.CATEGORY_THEATRE)
    "campus_map" -> FestArtwork.drawableForSlot(ArtworkSlot.CAMPUS_MAP)
    else -> FestArtwork.drawableForSlot(ArtworkSlot.HOME_HERO_BANNER)
}

private val DRIVE_ID_REGEX = Regex("""lh3\.googleusercontent\.com/d/([a-zA-Z0-9_-]+)""")

fun driveThumbnailUrl(imageKey: String, width: Int = 800): String {
    val match = DRIVE_ID_REGEX.find(imageKey)
    val fileId = match?.groupValues?.getOrNull(1)
    return if (!fileId.isNullOrBlank()) {
        "https://drive.google.com/thumbnail?id=$fileId&sz=w$width"
    } else {
        imageKey
    }
}

@Composable
fun RemoteOrLocalGalleryImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    useThumbnail: Boolean = false
) {
    val resolvedUrl = remember(imageKey, useThumbnail) {
        if (useThumbnail) driveThumbnailUrl(imageKey, 800) else imageKey
    }
    val isRemote = resolvedUrl.startsWith("http://", ignoreCase = true) ||
        resolvedUrl.startsWith("https://", ignoreCase = true)
    if (!isRemote) {
        Image(
            painter = painterResource(id = galleryDrawableForKey(resolvedUrl)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        return
    }

    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = resolvedUrl) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(resolvedUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 10000
                    readTimeout = 15000
                }
                try {
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = galleryDrawableForKey("bhu_hero")),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    galleryState: UiState<List<GalleryItem>>,
    onBack: () -> Unit,
    canUpload: Boolean = false,
    driveGalleryUrl: String = "",
    onFetchDriveImages: suspend () -> List<GalleryItem> = { emptyList() },
    onUploadToDrive: (uri: Uri, day: Int, caption: String, featured: Boolean) -> Unit = { _, _, _, _ -> }
) {
    var selectedDay by remember { mutableIntStateOf(0) }
    var lightboxItem by remember { mutableStateOf<GalleryItem?>(null) }
    var showUploadDialog by remember { mutableStateOf(false) }
    var driveImages by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }

    LaunchedEffect(driveGalleryUrl) {
        if (driveGalleryUrl.isNotBlank()) {
            driveImages = onFetchDriveImages()
        } else {
            driveImages = emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gallery_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd)
                        )
                    }
                },
                actions = {
                    if (canUpload) {
                        TextButton(onClick = { showUploadDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Upload to Drive")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            StateContainer(
                state = galleryState,
                emptyMessage = stringResource(R.string.gallery_empty)
            ) { allItems ->
                val combined = remember(allItems, driveImages) {
                    val existingUrls = allItems.map { it.imageKey }.toSet()
                    allItems + driveImages.filter { it.imageKey !in existingUrls }
                }
                val days = remember(combined) {
                    (listOf(1, 2, 3, 4, 5) + combined.map { it.day }.filter { it > 0 })
                        .distinct()
                        .sorted()
                }
                val filtered = remember(combined, selectedDay) {
                    val list = if (selectedDay == 0) combined else combined.filter { it.day == selectedDay }
                    list.sortedWith(compareBy<GalleryItem> { it.day }.thenBy { it.order })
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
                ) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                            item {
                                FilterChip(
                                    selected = selectedDay == 0,
                                    onClick = { selectedDay = 0 },
                                    label = { Text(stringResource(R.string.all_days)) }
                                )
                            }
                            items(days) { day ->
                                FilterChip(
                                    selected = selectedDay == day,
                                    onClick = { selectedDay = day },
                                    label = { Text(stringResource(R.string.day_label, day)) }
                                )
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = FestSpacing.lg),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(FestSpacing.xs))
                                Text(
                                    text = stringResource(R.string.gallery_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { item ->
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
                                            imageKey = item.imageKey,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxSize(),
                                            useThumbnail = true
                                        )
                                        Surface(
                                            color = BhuSaffronDeep,
                                            shape = FestDimens.PillShape,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(FestSpacing.sm)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.day_label, item.day),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(FestSpacing.md)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (item.caption.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                            Text(
                                                text = item.caption,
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
                            color = BhuSaffronDeep,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = stringResource(R.string.day_label, active.day),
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
                        imageKey = active.imageKey,
                        contentDescription = active.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                    Spacer(modifier = Modifier.height(FestSpacing.sm))
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (active.caption.isNotBlank()) {
                        Spacer(modifier = Modifier.height(FestSpacing.xxs))
                        Text(
                            text = active.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        DriveGalleryUploadDialog(
            driveUrlConfigured = driveGalleryUrl.isNotBlank(),
            onDismiss = { showUploadDialog = false },
            onUpload = { uri, day, caption, featured ->
                onUploadToDrive(uri, day, caption, featured)
                showUploadDialog = false
            }
        )
    }
}

@Composable
fun DriveGalleryUploadDialog(
    driveUrlConfigured: Boolean,
    onDismiss: () -> Unit,
    onUpload: (uri: Uri, day: Int, caption: String, featured: Boolean) -> Unit
) {
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var day by remember { mutableIntStateOf(1) }
    var caption by remember { mutableStateOf("") }
    var featured by remember { mutableStateOf(true) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload Image to Google Drive", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                if (!driveUrlConfigured) {
                    Text(
                        text = "Google Drive Web App URL is not configured. Set it in Admin -> Gallery first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                OutlinedButton(
                    onClick = { picker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (selectedUri != null) "Image selected (tap to change)" else "Choose Image from Device")
                }
                Text("Festival Day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    items((1..5).toList()) { d ->
                        FilterChip(
                            selected = day == d,
                            onClick = { day = d },
                            label = { Text("Day $d") }
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Title / Caption") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show in Home Carousel", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = driveUrlConfigured && selectedUri != null,
                onClick = {
                    val uri = selectedUri ?: return@Button
                    onUpload(uri, day, caption, featured)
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
