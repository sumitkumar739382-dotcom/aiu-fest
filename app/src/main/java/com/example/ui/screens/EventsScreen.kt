package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.automirrored.sharp.KeyboardArrowRight
import androidx.compose.material.icons.sharp.AccessTime
import androidx.compose.material.icons.sharp.BookmarkAdded
import androidx.compose.material.icons.sharp.BookmarkBorder
import androidx.compose.material.icons.sharp.Call
import androidx.compose.material.icons.sharp.Directions
import androidx.compose.material.icons.sharp.Gavel
import androidx.compose.material.icons.sharp.Info
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.NotificationsActive
import androidx.compose.material.icons.sharp.Person
import androidx.compose.material.icons.sharp.Rule
import androidx.compose.material.icons.sharp.Schedule
import androidx.compose.material.icons.sharp.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.FestEvent
import com.example.data.model.Performer
import com.example.data.model.Venue
import com.example.ui.components.CategoryBadge
import com.example.ui.components.DetailErrorBoundary
import com.example.ui.components.FestArtwork
import com.example.ui.components.FestArtworkBanner
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.StateContainer
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.theme.BhuSaffron
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestCardDefaults
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.theme.LocalFestDarkTheme
import com.example.ui.theme.StatusOpenGreen
import com.example.ui.theme.StatusOpenGreenDark
import com.example.ui.theme.StatusProgressAmber
import com.example.ui.theme.StatusProgressAmberDark
import com.example.ui.viewmodel.UiState

private val EVENT_CATEGORIES = listOf("All", "Music", "Dance", "Theatre", "Literary", "Fine Arts")
private val DAY_DATES = mapOf(
    1 to "06-01-2027",
    2 to "07-01-2027",
    3 to "08-01-2027",
    4 to "09-01-2027",
    5 to "10-01-2027"
)

@Composable
fun EventsScreen(
    eventsState: UiState<List<FestEvent>>,
    venuesState: UiState<List<Venue>>,
    savedEventIds: Set<String>,
    onEventClick: (String) -> Unit,
    onToggleSave: (FestEvent, String) -> Unit = { _, _ -> }
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) } // 0 = All Days
    val listState = rememberLazyListState()

    val venueMap = remember(venuesState) {
        (venuesState as? UiState.Success)?.data?.associateBy { it.id }.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.search_events)) },
            leadingIcon = { Icon(Icons.Sharp.Search, contentDescription = null) },
            singleLine = true,
            shape = FestDimens.CardShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FestSpacing.md, vertical = FestSpacing.xs)
                .testTag("events_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = FestSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
        ) {
            items(EVENT_CATEGORIES) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = {
                        Text(if (category == "All") stringResource(R.string.all_categories) else category)
                    },
                    modifier = Modifier.testTag("cat_chip_${category.lowercase()}")
                )
            }
        }

        StateContainer(
            state = eventsState,
            emptyMessage = stringResource(R.string.schedule_publish_soon)
        ) { events ->
            val hasAssignedDays = remember(events) { events.any { it.day > 0 } }

            if (hasAssignedDays) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = FestSpacing.md, vertical = FestSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    item {
                        FilterChip(
                            selected = selectedDay == 0,
                            onClick = { selectedDay = 0 },
                            label = { Text(stringResource(R.string.all_days)) }
                        )
                    }
                    items((1..5).toList()) { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text("${stringResource(R.string.day_label, day)} • ${DAY_DATES[day].orEmpty()}") }
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.schedule_publish_soon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = FestSpacing.md, vertical = FestSpacing.xxs)
                )
            }

            val filtered = remember(events, searchQuery, selectedCategory, selectedDay, venueMap, hasAssignedDays) {
                val q = searchQuery.trim().lowercase()
                events.filter { ev ->
                    val matchesCategory = selectedCategory == "All" || ev.category.equals(selectedCategory, ignoreCase = true)
                    val matchesDay = !hasAssignedDays || selectedDay == 0 || ev.day == selectedDay
                    val venueName = venueMap[ev.venueId]?.name.orEmpty().lowercase()
                    val matchesSearch = q.isEmpty() ||
                        ev.title.lowercase().contains(q) ||
                        ev.hindiName.orEmpty().lowercase().contains(q) ||
                        ev.description.lowercase().contains(q) ||
                        ev.rules.lowercase().contains(q) ||
                        ev.judgingCriteria.lowercase().contains(q) ||
                        venueName.contains(q)
                    matchesCategory && matchesDay && matchesSearch
                }
            }

            if (filtered.isEmpty()) {
                StateContainer(
                    state = UiState.Success(emptyList<FestEvent>()),
                    emptyMessage = stringResource(R.string.empty_results)
                ) {}
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                ) {
                    item {
                        FestCard {
                            Column(
                                modifier = Modifier.padding(FestSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                            ) {
                                Text(
                                    text = "Tentative Schedule Highlights (06-01-2027 to 10-01-2027)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "06-01-2027 (Day 1): Manager's Meet (09:30 AM, Senate Hall) • Cultural Procession (01:00 PM, Main Gate of Institute of Environment & Sustainable Development) • Opening Ceremony (04:00 PM) • Folk Orchestra (06:00 PM)\n10-01-2027 (Day 5): Valedictory Ceremony (10:00 AM, Swatantrata Bhawan)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { event ->
                        val venueName = venueMap[event.venueId]?.name
                            ?: event.venueId.ifBlank { stringResource(R.string.venue_missing_placeholder) }
                        val isSaved = savedEventIds.contains(event.id)
                        EventListCard(
                            event = event,
                            venueName = venueName,
                            isSaved = isSaved,
                            onClick = { onEventClick(event.id) },
                            onToggleSave = { onToggleSave(event, venueName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventListCard(
    event: FestEvent,
    venueName: String,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    val timingText = when {
        event.day > 0 -> {
            val dur = if (event.durationMin > 0) stringResource(R.string.duration_minutes, event.durationMin)
            else formatBrochureTiming(event)
            "${event.startTime.ifBlank { stringResource(R.string.to_be_announced) }} • $dur"
        }
        else -> formatBrochureTiming(event)
    }

    FestCard(
        onClick = onClick,
        modifier = Modifier.testTag("event_card_${event.id}")
    ) {
        Column(modifier = Modifier.padding(FestSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryBadge(category = event.category.ifBlank { "Music" })
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    Surface(
                        color = if (event.day > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = FestDimens.PillShape
                    ) {
                        Text(
                            text = if (event.day > 0) "${stringResource(R.string.day_label, event.day)} • ${DAY_DATES[event.day].orEmpty()}" else stringResource(R.string.to_be_announced),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (event.day > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = FestSpacing.xxs)
                        )
                    }
                    IconButton(
                        onClick = onToggleSave,
                        modifier = Modifier.testTag("event_save_btn_${event.id}")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Sharp.BookmarkAdded else Icons.Sharp.BookmarkBorder,
                            contentDescription = stringResource(
                                if (isSaved) R.string.saved_tag else R.string.not_saved_tag
                            ),
                            tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            Text(
                text = if (!event.hindiName.isNullOrBlank()) "${event.title} (${event.hindiName})" else event.title,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(FestSpacing.xs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Sharp.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(FestSpacing.xs))
                Text(
                    text = timingText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (event.maxTotal > 0) {
                Spacer(modifier = Modifier.height(FestSpacing.xxs))
                Text(
                    text = "Max total: ${event.maxTotal} (${event.maxParticipants} participants, ${event.maxAccompanists} accompanists) • ${event.entriesPerUniversity} entry/univ",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(FestSpacing.xxs))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Sharp.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(FestSpacing.xs))
                Text(
                    text = "Venue: $venueName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatBrochureTiming(event: FestEvent): String {
    val minM = event.minMinutes
    val maxM = event.maxMinutes
    val base = when {
        minM != null && maxM != null && minM == maxM -> "$maxM mins"
        minM != null && maxM != null -> "$minM–$maxM mins"
        maxM != null -> "Up to $maxM mins"
        minM != null -> "Min $minM mins"
        else -> "Schedule: To be announced"
    }
    return if (event.setupMinutes != null && event.setupMinutes > 0) {
        "$base (+${event.setupMinutes} min setup)"
    } else {
        base
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(
    eventsState: UiState<List<FestEvent>>,
    event: FestEvent?,
    venue: Venue?,
    performers: List<Performer>,
    isSaved: Boolean,
    onBack: () -> Unit,
    onOpenVenue: (String) -> Unit,
    onToggleSave: (FestEvent, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    // Registered unconditionally per Compose rules; only launched on Android 13 (API 33+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        if (event != null) {
            val vName = venue?.name?.takeIf { it.isNotBlank() } ?: event.venueId
            onToggleSave(event, vName)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = event?.category?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.nav_events)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("event_detail_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Sharp.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        // Loading state before events load
        if (eventsState is UiState.Loading && event == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(FestSpacing.lg)
                    .testTag("event_detail_loading"),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(FestSpacing.sm))
                Text(
                    text = stringResource(R.string.loading_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        // Error boundary / missing event fallback (never crash)
        if (eventsState is UiState.Error || event == null) {
            DetailErrorBoundary(
                message = (eventsState as? UiState.Error)?.message,
                containerTag = "event_error_boundary",
                buttonTag = "event_error_go_back",
                onBack = onBack,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val resolvedCategory = event.category.ifBlank { "Music" }
        val resolvedTitle = event.title.ifBlank { stringResource(R.string.nav_events) }
        val resolvedSchedulePill = if (event.day > 0) {
            val timePart = event.startTime.ifBlank { stringResource(R.string.to_be_announced) }
            "${stringResource(R.string.day_label, event.day)} • $timePart"
        } else {
            stringResource(R.string.schedule_publish_soon)
        }
        val resolvedDurationPill = when {
            event.durationMin > 0 -> stringResource(R.string.duration_minutes, event.durationMin)
            event.minMinutes != null || event.maxMinutes != null -> formatBrochureTiming(event)
            else -> stringResource(R.string.to_be_announced)
        }
        val resolvedVenueName = venue?.name?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.venue_missing_placeholder)
        val resolvedDescription = event.description.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.event_description_placeholder)
        val resolvedRules = event.rules.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.to_be_announced)
        val resolvedJudging = event.judgingCriteria.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.to_be_announced)
        val resolvedCoordName = event.coordinatorName.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.to_be_announced)
        val resolvedHowToReach = venue?.howToReach?.takeIf { it.isNotBlank() }
            ?: venue?.directions?.firstOrNull()?.steps?.joinToString(" • ")?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.venue_missing_placeholder)
        val missingVenueSnack = stringResource(R.string.venue_missing_placeholder)

        val sortedPerformers = remember(performers) {
            performers.sortedBy { it.order }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("event_detail_list"),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            // (a) HEADER: artwork slot, category tag, day/time/duration, strong title, venue
            item {
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                    FestArtworkBanner(
                        slot = FestArtwork.slotForCategory(resolvedCategory),
                        contentDescription = resolvedTitle
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CategoryBadge(category = resolvedCategory)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = resolvedSchedulePill,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = resolvedDurationPill,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                            )
                        }
                    }
                    Text(
                        text = resolvedTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (!event.hindiName.isNullOrBlank()) {
                        Text(
                            text = event.hindiName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Sharp.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.xs))
                        Text(
                            text = "${stringResource(R.string.venue_heading)}: $resolvedVenueName",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Participation & Timing Specs from official brochure
            if (event.maxTotal > 0) {
                item {
                    FestCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                        ) {
                            FestSectionHeader(
                                title = "Participation & Timing",
                                icon = Icons.Sharp.AccessTime
                            )
                            Text(
                                text = "Participants: max ${event.maxParticipants} • Accompanists: max ${event.maxAccompanists} • Total limit: ${event.maxTotal}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Entries per university: ${event.entriesPerUniversity}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val setupText = event.setupMinutes?.let { "$it min" } ?: "None"
                            val minMaxText = when {
                                event.minMinutes != null && event.maxMinutes != null -> "${event.minMinutes}–${event.maxMinutes} mins"
                                event.maxMinutes != null -> "Up to ${event.maxMinutes} mins"
                                else -> stringResource(R.string.to_be_announced)
                            }
                            Text(
                                text = "Performance time: $minMaxText • Stage setup: $setupText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // (c) "Program schedule"
            item {
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                    FestSectionHeader(
                        title = stringResource(R.string.program_schedule_heading),
                        icon = Icons.Sharp.Schedule,
                        trailing = if (sortedPerformers.isNotEmpty()) {
                            stringResource(R.string.slots_count, sortedPerformers.size)
                        } else null
                    )

                    if (sortedPerformers.isEmpty()) {
                        FestCard(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = stringResource(R.string.performers_empty_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(FestSpacing.md)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                            sortedPerformers.forEach { performer ->
                                PerformerScheduleRow(performer = performer)
                            }
                        }
                    }
                }
            }

            // (d) "Venue and map"
            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        FestSectionHeader(
                            title = stringResource(R.string.venue_and_map_heading),
                            icon = Icons.Sharp.LocationOn
                        )

                        GoogleMapsEmbedView(
                            query = venue?.let { "${it.name}, Banaras Hindu University, Varanasi" }
                                ?: "Banaras Hindu University, Varanasi"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .clip(FestDimens.CardShape)
                                .clickable(enabled = venue != null) {
                                    venue?.let { onOpenVenue(it.id) }
                                }
                                .padding(vertical = FestSpacing.xxs),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedVenueName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${stringResource(R.string.how_to_reach_heading)}: $resolvedHowToReach",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (venue != null) {
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                if (venue.liveStatus.isNotBlank()) {
                                    LiveStatusBadge(status = venue.liveStatus)
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Sharp.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.tap_for_directions),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (venue != null && venue.hasCoordinates) {
                                    openGoogleMapsDirections(
                                        context = context,
                                        lat = venue.lat,
                                        lng = venue.lng,
                                        label = venue.name,
                                        onError = onShowMessage
                                    )
                                } else {
                                    onShowMessage(missingVenueSnack)
                                }
                            },
                            enabled = venue != null && venue.hasCoordinates,
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .testTag("event_get_directions_button")
                        ) {
                            Icon(Icons.Sharp.Directions, contentDescription = null)
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(
                                if (venue != null && venue.hasCoordinates) {
                                    stringResource(R.string.get_directions_google_maps)
                                } else {
                                    "Venue coordinates: ${stringResource(R.string.to_be_announced)}"
                                }
                            )
                        }
                    }
                }
            }

            // (e) Rules and judging criteria
            item {
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                    FestCard {
                        Column(modifier = Modifier.padding(FestSpacing.md)) {
                            FestSectionHeader(
                                title = stringResource(R.string.rules_heading),
                                icon = Icons.Sharp.Rule
                            )
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            Text(
                                text = resolvedRules,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    FestCard {
                        Column(modifier = Modifier.padding(FestSpacing.md)) {
                            FestSectionHeader(
                                title = stringResource(R.string.judging_heading),
                                icon = Icons.Sharp.Gavel
                            )
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            Text(
                                text = resolvedJudging,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // (f) Coordinator contact, tap to call
            item {
                FestCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Sharp.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                Text(
                                    text = stringResource(R.string.coordinator_heading),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(FestSpacing.xxs))
                            Text(
                                text = resolvedCoordName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (event.coordinatorPhone.isNotBlank()) {
                                Text(
                                    text = event.coordinatorPhone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Button(
                            onClick = {
                                dialPhoneNumber(context, event.coordinatorPhone, onError = onShowMessage)
                            },
                            enabled = event.coordinatorPhone.isNotBlank(),
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .testTag("call_coordinator_button")
                        ) {
                            Icon(Icons.Sharp.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(stringResource(R.string.call_now))
                        }
                    }
                }
            }

            // (g) "Save to My Schedule" button
            item {
                Button(
                    onClick = {
                        // Android 13 (API 33+) only for POST_NOTIFICATIONS; skip permission prompt on Android 10-12
                        if (!isSaved && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleSave(event, venue?.name ?: event.venueId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    ),
                    shape = FestDimens.CardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("save_schedule_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Sharp.NotificationsActive else Icons.Sharp.BookmarkAdded,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                    Text(
                        text = if (isSaved) stringResource(R.string.saved_in_schedule) else stringResource(R.string.save_to_schedule),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PerformerScheduleRow(performer: Performer) {
    val isDark = LocalFestDarkTheme.current
    val normalizedStatus = performer.status.lowercase()
    val isLive = normalizedStatus == "live"
    val isDone = normalizedStatus == "done"

    val statusText = when {
        isLive -> stringResource(R.string.status_live)
        isDone -> stringResource(R.string.status_done)
        else -> stringResource(R.string.status_upcoming)
    }

    val statusTextColor = when {
        isLive -> if (isDark) StatusProgressAmberDark else StatusProgressAmber
        isDone -> if (isDark) StatusOpenGreenDark else StatusOpenGreen
        else -> MaterialTheme.colorScheme.primary
    }

    val containerColor = if (isLive) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isDark) 0.45f else 0.7f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderStroke = if (isLive) {
        BorderStroke(1.5.dp, BhuSaffron)
    } else {
        FestCardDefaults.border()
    }

    Card(
        shape = FestDimens.CardShape,
        colors = FestCardDefaults.colors(containerColor),
        elevation = FestCardDefaults.elevation(),
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("performer_row_${performer.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = FestSpacing.md, vertical = FestSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isLive) BhuSaffronDeep else MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    text = "${performer.order}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isLive) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = performer.name.ifBlank { "Participant" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                    Surface(
                        color = statusTextColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                        shape = FestDimens.PillShape,
                        border = BorderStroke(FestDimens.BorderWidth, statusTextColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTextColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = FestSpacing.xs, vertical = 3.dp)
                        )
                    }
                }

                if (performer.university.isNotBlank()) {
                    Text(
                        text = performer.university,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }

                val slotText = buildString {
                    append(performer.startTime.ifBlank { "--:--" })
                    if (performer.endTime.isNotBlank()) {
                        append(" to ")
                        append(performer.endTime)
                    }
                }
                Text(
                    text = slotText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
