package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.GalleryItem
import com.example.ui.components.ArtworkSlot
import com.example.ui.components.FestArtwork
import com.example.ui.components.FestCardDefaults
import com.example.ui.components.StateContainer
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.UiState

fun galleryDrawableForKey(imageKey: String): Int = when (imageKey.trim().lowercase()) {
    "cultural_music" -> FestArtwork.drawableForSlot(ArtworkSlot.MUSIC_DANCE_BANNER)
    "theatre_arts" -> FestArtwork.drawableForSlot(ArtworkSlot.THEATRE_LITERARY_BANNER)
    "campus_map" -> FestArtwork.drawableForSlot(ArtworkSlot.CAMPUS_MAP)
    else -> FestArtwork.drawableForSlot(ArtworkSlot.HOME_HERO_BANNER)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    galleryState: UiState<List<GalleryItem>>,
    onBack: () -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(0) }
    var lightboxItem by remember { mutableStateOf<GalleryItem?>(null) }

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
                }
            )
        }
    ) { innerPadding ->
        StateContainer(
            state = galleryState,
            isEmpty = { it.isEmpty() },
            emptyMessage = stringResource(R.string.gallery_empty),
            modifier = Modifier.padding(innerPadding)
        ) { allItems ->
            val days = remember(allItems) {
                (listOf(1, 2, 3, 4, 5) + allItems.map { it.day }.filter { it > 0 })
                    .distinct()
                    .sorted()
            }
            val filtered = remember(allItems, selectedDay) {
                val list = if (selectedDay == 0) allItems else allItems.filter { it.day == selectedDay }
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
                                label = { Text(stringResource(R.string.day_format, day)) }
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
                                    Image(
                                        painter = painterResource(id = galleryDrawableForKey(item.imageKey)),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = BhuSaffronDeep,
                                        shape = FestDimens.PillShape,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(FestSpacing.sm)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.day_format, item.day),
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
                                text = stringResource(R.string.day_format, active.day),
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
                    Image(
                        painter = painterResource(id = galleryDrawableForKey(active.imageKey)),
                        contentDescription = active.title,
                        contentScale = ContentScale.Crop,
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
}
