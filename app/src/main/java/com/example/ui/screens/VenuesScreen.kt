package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.sharp.Directions
import androidx.compose.material.icons.sharp.Flag
import androidx.compose.material.icons.sharp.Groups
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.Map
import androidx.compose.material.icons.sharp.Person
import androidx.compose.material.icons.sharp.PhotoLibrary
import androidx.compose.material.icons.sharp.QrCode2
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.OfficialFestContent
import com.example.data.model.Venue
import com.example.ui.components.DetailErrorBoundary
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.LiveStatusBadge
import com.example.ui.components.StateContainer
import com.example.ui.components.openGoogleMapsDirections
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.viewmodel.UiState

@Composable
fun VenuesScreen(
    venuesState: UiState<List<Venue>>,
    onVenueClick: (String) -> Unit,
    officialContent: OfficialFestContent = OfficialFestContent()
) {
    val listState = rememberLazyListState()
    StateContainer(
        state = venuesState,
        emptyMessage = stringResource(R.string.venues_publish_soon)
    ) { venues ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            item {
                var selectedMapQuery by remember { mutableStateOf("Banaras Hindu University, Varanasi") }
                FestSectionHeader(
                    title = stringResource(R.string.campus_map_title),
                    icon = Icons.Sharp.Map
                )
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                ) {
                    FilterChip(
                        selected = selectedMapQuery == "Banaras Hindu University, Varanasi",
                        onClick = { selectedMapQuery = "Banaras Hindu University, Varanasi" },
                        label = { Text("BHU Campus") }
                    )
                    venues.forEach { v ->
                        val q = "${v.name}, Banaras Hindu University, Varanasi"
                        FilterChip(
                            selected = selectedMapQuery == q,
                            onClick = { selectedMapQuery = q },
                            label = { Text(v.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                GoogleMapsEmbedView(query = selectedMapQuery)
            }

            item {
                FestSectionHeader(
                    title = stringResource(R.string.all_venues_heading),
                    icon = Icons.Sharp.LocationOn,
                    trailing = "${venues.size}"
                )
            }

            items(venues, key = { it.id }) { venue ->
                FestCard(
                    onClick = { onVenueClick(venue.id) },
                    modifier = Modifier.testTag("venue_card_${venue.id}")
                ) {
                    Column(modifier = Modifier.padding(FestSpacing.md)) {
                        VenueMediaPhoto(
                            venueId = venue.id,
                            venueName = venue.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                        Spacer(modifier = Modifier.height(FestSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = venue.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            if (venue.liveStatus.isNotBlank()) {
                                LiveStatusBadge(status = venue.liveStatus)
                            } else if (venue.qrOnBrochure) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = FestDimens.PillShape
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Sharp.QrCode2,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.brochure_qr_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        if (venue.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            Text(
                                text = venue.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(FestSpacing.xs))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Sharp.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${stringResource(R.string.coordinator_heading)}: ${venue.coordinatorName.ifBlank { stringResource(R.string.unavailable) }}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (venue.capacity > 0 || venue.facilities.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(FestSpacing.sm))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                            ) {
                                if (venue.capacity > 0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Sharp.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                        Text(
                                            text = stringResource(R.string.capacity_label, venue.capacity),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                                if (venue.facilities.isNotEmpty()) {
                                    Text(
                                        text = venue.facilities.take(3).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (officialContent.gates.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = stringResource(R.string.campus_gates_heading),
                                icon = Icons.Sharp.Flag,
                                trailing = "${officialContent.gates.size}"
                            )
                            BulletList(officialContent.gates)
                        }
                    }
                }
            }

            if (officialContent.howToReach.options.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                        ) {
                            FestSectionHeader(
                                title = stringResource(R.string.travel_routes_heading),
                                icon = Icons.Sharp.Directions
                            )
                            if (officialContent.howToReach.mainEntry.isNotBlank()) {
                                Text(
                                    text = "Main Entry Gate: ${officialContent.howToReach.mainEntry}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            officialContent.howToReach.options.forEach { option ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${option.from} (~${option.distanceKm} km)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Via ${option.via.joinToString(" → ")}",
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VenueDetailScreen(
    venuesState: UiState<List<Venue>>,
    venue: Venue?,
    allVenues: List<Venue>,
    onBack: () -> Unit,
    onSelectOtherVenue: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    officialContent: OfficialFestContent = OfficialFestContent()
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = venue?.name ?: stringResource(R.string.nav_venues),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("venue_detail_back")) {
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = stringResource(R.string.back_cd))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (venuesState is UiState.Loading && venue == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(FestSpacing.lg),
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

        if (venuesState is UiState.Error || venue == null) {
            DetailErrorBoundary(
                message = (venuesState as? UiState.Error)?.message,
                containerTag = "venue_error_boundary",
                buttonTag = "venue_error_go_back",
                onBack = onBack,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val resolvedHowToReach = venue.howToReach.takeIf { it.isNotBlank() }
            ?: venue.directions.firstOrNull()?.steps?.joinToString(" • ").orEmpty()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (venue.liveStatus.isNotBlank()) {
                            LiveStatusBadge(status = venue.liveStatus)
                        } else if (venue.qrOnBrochure) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = FestDimens.PillShape
                            ) {
                                Text(
                                    text = stringResource(R.string.brochure_qr_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = FestDimens.PillShape
                        ) {
                            Text(
                                text = if (venue.capacity > 0) stringResource(R.string.capacity_label, venue.capacity)
                                else "Capacity: ${stringResource(R.string.to_be_announced)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                            )
                        }
                    }
                    Text(
                        text = venue.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    VenueMediaPhoto(
                        venueId = venue.id,
                        venueName = venue.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    )
                    Text(
                        text = venue.description.ifBlank { "Venue details: ${stringResource(R.string.to_be_announced)}" },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    FestCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(FestSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Column {
                                Text(
                                    text = stringResource(R.string.coordinator_heading),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = venue.coordinatorName.ifBlank { stringResource(R.string.unavailable) },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (venue.facilities.isNotEmpty()) {
                item {
                    FestSectionHeader(title = stringResource(R.string.facilities_heading))
                    Spacer(modifier = Modifier.height(FestSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                    ) {
                        venue.facilities.forEach { facility ->
                            AssistChip(
                                onClick = {},
                                label = { Text(facility) },
                                shape = FestDimens.CardShape
                            )
                        }
                    }
                }
            }

            item {
                FestCard {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                    ) {
                        FestSectionHeader(
                            title = stringResource(R.string.campus_map_title),
                            icon = Icons.Sharp.Map
                        )
                        GoogleMapsEmbedView(query = "${venue.name}, Banaras Hindu University, Varanasi")
                        if (resolvedHowToReach.isNotBlank()) {
                            Text(
                                text = "${stringResource(R.string.how_to_reach_heading)}: $resolvedHowToReach",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                if (venue.hasCoordinates) {
                                    openGoogleMapsDirections(
                                        context = context,
                                        lat = venue.lat,
                                        lng = venue.lng,
                                        label = venue.name,
                                        onError = onShowMessage
                                    )
                                } else {
                                    onShowMessage(context.getString(R.string.to_be_announced))
                                }
                            },
                            enabled = venue.hasCoordinates,
                            shape = FestDimens.CardShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                                .testTag("open_in_maps_button")
                        ) {
                            Icon(Icons.Sharp.Directions, contentDescription = null)
                            Spacer(modifier = Modifier.width(FestSpacing.xs))
                            Text(
                                if (venue.hasCoordinates) {
                                    stringResource(R.string.get_directions_google_maps)
                                } else {
                                    "Venue coordinates: ${stringResource(R.string.to_be_announced)}"
                                }
                            )
                        }
                    }
                }
            }

            if (venue.directions.isNotEmpty()) {
                item {
                    FestSectionHeader(
                        title = stringResource(R.string.directions_heading),
                        icon = Icons.Sharp.Directions
                    )
                }

                items(venue.directions) { dir ->
                    FestCard {
                        Column(modifier = Modifier.padding(FestSpacing.md)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Sharp.Directions,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(FestSpacing.xs))
                                Text(
                                    text = stringResource(R.string.from_landmark, dir.from),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(FestSpacing.xs))
                            dir.steps.forEachIndexed { idx, step ->
                                Row(modifier = Modifier.padding(vertical = FestSpacing.xxs)) {
                                    Text(
                                        text = "${idx + 1}.",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(FestSpacing.lg)
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (officialContent.howToReach.options.isNotEmpty()) {
                item {
                    FestCard {
                        Column(
                            modifier = Modifier.padding(FestSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            FestSectionHeader(
                                title = stringResource(R.string.travel_routes_heading),
                                icon = Icons.Sharp.Directions
                            )
                            if (officialContent.howToReach.mainEntry.isNotBlank()) {
                                Text(
                                    text = "Main Entry: ${officialContent.howToReach.mainEntry}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            officialContent.howToReach.options.forEach { option ->
                                Text(
                                    text = "${option.from} (${option.distanceKm} km): ${option.via.joinToString(" → ")}",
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

internal fun isAllowedMapsEmbedUri(uri: Uri?): Boolean {
    if (uri == null || uri.scheme?.lowercase() != "https") return false
    val host = uri.host?.lowercase().orEmpty()
    val path = uri.path.orEmpty()
    return when {
        host == "maps.google.com" -> true
        host == "google.com" || host == "www.google.com" -> path == "/maps" || path.startsWith("/maps/")
        else -> false
    }
}

private fun handleMapsWebViewNavigation(view: WebView?, uri: Uri?): Boolean {
    if (uri == null) return true
    if (isAllowedMapsEmbedUri(uri)) {
        return false
    }
    val scheme = uri.scheme?.lowercase()
    if (scheme == "https" || scheme == "geo") {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            view?.context?.startActivity(intent)
        }
    }
    return true
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun GoogleMapsEmbedView(query: String, modifier: Modifier = Modifier) {
    val embedUrl = "https://maps.google.com/maps?q=${Uri.encode(query)}&z=16&output=embed"
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean = handleMapsWebViewNavigation(view, request?.url)

                    @Deprecated("Deprecated in Java")
                    @Suppress("DEPRECATION")
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        url: String?
                    ): Boolean = handleMapsWebViewNavigation(view, url?.let(Uri::parse))
                }
                val parsed = Uri.parse(embedUrl)
                if (isAllowedMapsEmbedUri(parsed)) {
                    tag = embedUrl
                    loadUrl(embedUrl)
                }
            }
        },
        update = { webView ->
            if (webView.tag != embedUrl) {
                val parsed = Uri.parse(embedUrl)
                if (isAllowedMapsEmbedUri(parsed)) {
                    webView.tag = embedUrl
                    webView.loadUrl(embedUrl)
                }
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline)
    )
}

@DrawableRes
private fun venuePhotoRes(venueId: String): Int? = when (venueId) {
    "swatantrata_bhawan" -> R.drawable.venue_swatantrata_bhawan
    "pt_onkar_nath_thakur_prekshagrih" -> R.drawable.venue_onkar_nath
    "faculty_lounge_faculty_of_law" -> R.drawable.venue_faculty_of_law
    "faculty_of_visual_arts" -> R.drawable.venue_visual_arts
    "k_n_udupa_auditorium" -> R.drawable.venue_k_n_udupa
    else -> null
}

@Composable
private fun VenueMediaPhoto(
    venueId: String,
    venueName: String,
    modifier: Modifier = Modifier
) {
    val photoRes = venuePhotoRes(venueId)
    if (photoRes != null) {
        Image(
            painter = painterResource(id = photoRes),
            contentDescription = venueName,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(FestDimens.CardShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FestDimens.CardShape)
        )
    } else {
        MediaPhotoPlaceholder(
            label = "Venue photo placeholder",
            modifier = modifier
        )
    }
}

@Composable
private fun MediaPhotoPlaceholder(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Sharp.PhotoLibrary,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
