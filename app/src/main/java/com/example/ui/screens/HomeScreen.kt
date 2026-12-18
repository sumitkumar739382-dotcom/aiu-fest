package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.AccountBalance
import androidx.compose.material.icons.sharp.AdminPanelSettings
import androidx.compose.material.icons.sharp.Badge
import androidx.compose.material.icons.sharp.BookmarkAdded
import androidx.compose.material.icons.sharp.Call
import androidx.compose.material.icons.sharp.Campaign
import androidx.compose.material.icons.sharp.Description
import androidx.compose.material.icons.sharp.Email
import androidx.compose.material.icons.sharp.Emergency
import androidx.compose.material.icons.sharp.Event
import androidx.compose.material.icons.sharp.Gavel
import androidx.compose.material.icons.sharp.Groups
import androidx.compose.material.icons.sharp.Info
import androidx.compose.material.icons.sharp.Inventory2
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.PhotoLibrary
import androidx.compose.material.icons.sharp.Settings
import androidx.compose.material.icons.sharp.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.model.Contingent
import com.example.data.model.EmergencyContact
import com.example.data.model.GalleryItem
import com.example.data.model.Highlight
import com.example.data.model.OfficialFestContent
import com.example.data.model.RoleGuard
import com.example.ui.components.ArtworkSlot
import com.example.ui.components.FestArtwork
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.components.StateContainer
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openBrochurePdf
import com.example.ui.components.openEmailAddress
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BhuSaffronDeep
import com.example.ui.theme.FestCardDefaults
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing
import com.example.ui.theme.KashiGold
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

private data class QuickServiceTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isEmergency: Boolean = false,
    val badgeCount: Int = 0,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    highlightsState: UiState<List<Highlight>>,
    emergencyContactsState: UiState<List<EmergencyContact>>,
    appConfig: AppConfig,
    unreadNoticesCount: Int,
    myContingent: Contingent?,
    staffSession: StaffSessionState,
    onNavigateToEvents: () -> Unit,
    onNavigateToVenues: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onNavigateToHelp: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onOpenEvent: (String) -> Unit,
    officialContent: OfficialFestContent = OfficialFestContent(),
    onNavigateToRegistration: () -> Unit = {},
    onNavigateToCommittee: () -> Unit = {},
    onNavigateToRulesInfo: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onNavigateToAccommodation: () -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    galleryState: UiState<List<GalleryItem>> = UiState.Success(emptyList()),
    onNavigateToGallery: () -> Unit = {},
    onNavigateToLostAndFound: () -> Unit = {},
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isStaffAdmin = (staffSession as? StaffSessionState.Authenticated)?.let {
        RoleGuard.canAccessAdmin(it.role, it.staff.disabled)
    } == true

    val tiles = buildList {
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_events),
                subtitle = stringResource(R.string.tile_events_sub),
                icon = Icons.Sharp.Event,
                testTag = "tile_events",
                onClick = onNavigateToEvents
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_venues),
                subtitle = stringResource(R.string.tile_venues_sub),
                icon = Icons.Sharp.LocationOn,
                testTag = "tile_venues",
                onClick = onNavigateToVenues
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_gallery),
                subtitle = stringResource(R.string.tile_gallery_sub),
                icon = Icons.Sharp.PhotoLibrary,
                testTag = "tile_gallery",
                onClick = onNavigateToGallery
            )
        )
        add(
            QuickServiceTile(
                title = "Lost & Found",
                subtitle = "Report or find lost items with photos",
                icon = Icons.Sharp.Inventory2,
                testTag = "tile_lost_and_found",
                onClick = onNavigateToLostAndFound
            )
        )
        if (false) {
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_registration),
                subtitle = stringResource(R.string.tile_registration_sub),
                icon = Icons.Sharp.AccountBalance,
                testTag = "tile_registration",
                onClick = onNavigateToRegistration
            )
        )
        }
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_committee),
                subtitle = stringResource(R.string.tile_committee_sub),
                icon = Icons.Sharp.Badge,
                testTag = "tile_committee",
                onClick = onNavigateToCommittee
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_rules_info),
                subtitle = stringResource(R.string.tile_rules_info_sub),
                icon = Icons.Sharp.Gavel,
                testTag = "tile_rules_info",
                onClick = onNavigateToRulesInfo
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_about),
                subtitle = stringResource(R.string.tile_about_sub),
                icon = Icons.Sharp.Info,
                testTag = "tile_about",
                onClick = onNavigateToAbout
            )
        )
        add(
            QuickServiceTile(
                title = "Accommodation",
                subtitle = "Hostels & Google Maps directions",
                icon = Icons.Sharp.AccountBalance,
                testTag = "tile_accommodation",
                onClick = onNavigateToAccommodation
            )
        )
        add(
            QuickServiceTile(
                title = "Messages",
                subtitle = "Official messages from AIU & BHU dignitaries",
                icon = Icons.Sharp.Info,
                testTag = "tile_messages",
                onClick = onNavigateToMessages
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_notices),
                subtitle = stringResource(R.string.tile_notices_sub),
                icon = Icons.Sharp.Campaign,
                badgeCount = unreadNoticesCount,
                testTag = "tile_notices",
                onClick = onNavigateToNotices
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_emergency),
                subtitle = stringResource(R.string.tile_emergency_sub),
                icon = Icons.Sharp.Emergency,
                isEmergency = true,
                testTag = "tile_emergency",
                onClick = onNavigateToHelp
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_schedule),
                subtitle = stringResource(R.string.tile_schedule_sub),
                icon = Icons.Sharp.BookmarkAdded,
                testTag = "tile_schedule",
                onClick = onNavigateToSettings
            )
        )
        if (false) {
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_contingents),
                subtitle = stringResource(R.string.tile_contingents_sub),
                icon = Icons.Sharp.Groups,
                testTag = "tile_contingents",
                onClick = onNavigateToHelp
            )
        )
        }
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_settings),
                subtitle = stringResource(R.string.tile_settings_sub),
                icon = Icons.Sharp.Settings,
                testTag = "tile_settings",
                onClick = onNavigateToSettings
            )
        )
        if (isStaffAdmin) {
            add(
                QuickServiceTile(
                    title = stringResource(R.string.tile_admin),
                    subtitle = stringResource(R.string.tile_admin_sub),
                    icon = Icons.Sharp.AdminPanelSettings,
                    testTag = "tile_admin",
                    onClick = onNavigateToAdmin
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(FestSpacing.md),
        verticalArrangement = Arrangement.spacedBy(FestSpacing.md)
    ) {
        if (appConfig.minSupportedVersionCode > com.example.BuildConfig.VERSION_CODE) {
            item {
                FestCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("update_required_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Sharp.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Column {
                            Text(
                                text = stringResource(R.string.update_required_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(FestSpacing.xxs))
                            Text(
                                text = stringResource(R.string.update_required_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        if (appConfig.maintenanceMode) {
            item {
                FestCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Sharp.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Text(
                            text = appConfig.bannerMessage.ifBlank { stringResource(R.string.maintenance_active_banner) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Welcome Hero Banner (Text Only)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = FestSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
            ) {
                val fest = officialContent.festival
                val pillText = "06-10 January 2027"
                Surface(
                    color = BhuSaffronDeep,
                    shape = FestDimens.PillShape
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                    )
                }
                Text(
                    text = if (fest.brandNameHindi.isNotBlank()) {
                        "${fest.brandName} • ${fest.brandNameHindi}"
                    } else {
                        fest.brandName.ifBlank { stringResource(R.string.welcome_title) }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (myContingent != null) {
                        "${myContingent.universityName} (${myContingent.state})"
                    } else if (fest.fullName.isNotBlank()) {
                        "${fest.fullName} • ${fest.host}"
                    } else {
                        stringResource(R.string.welcome_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Official Brochure Card
        item {
            FestCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Sharp.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.official_brochure_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.official_brochure_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { openBrochurePdf(context, onError = onShowMessage) },
                        shape = FestDimens.PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF7941D),
                            contentColor = Color(0xFF3A1A1A)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_brochure_button")
                    ) {
                        Text(
                            text = stringResource(R.string.view_brochure),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Gallery Auto-Scroll Carousel (Selected Images)
        val featuredGallery = (galleryState as? UiState.Success)?.data
            ?.filter { it.featured }
            ?.sortedBy { it.order }
            .orEmpty()
        if (featuredGallery.isNotEmpty()) {
            item {
                val pagerState = rememberPagerState(pageCount = { featuredGallery.size })
                LaunchedEffect(featuredGallery.size) {
                    if (featuredGallery.size > 1) {
                        while (true) {
                            delay(3500L)
                            val next = (pagerState.currentPage + 1) % featuredGallery.size
                            pagerState.animateScrollToPage(next)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FestSectionHeader(
                        title = stringResource(R.string.gallery_carousel_title),
                        icon = Icons.Sharp.PhotoLibrary
                    )
                    TextButton(onClick = onNavigateToGallery) {
                        Text(stringResource(R.string.view_all_gallery))
                    }
                }
                Spacer(modifier = Modifier.height(FestSpacing.xs))
                Card(
                    shape = FestDimens.CardShape,
                    border = BorderStroke(1.5.dp, KashiGold),
                    elevation = FestCardDefaults.elevation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onNavigateToGallery)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val item = featuredGallery[page]
                            Box(modifier = Modifier.fillMaxSize()) {
                                RemoteOrLocalGalleryImage(
                                    imageKey = item.imageKey,
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxSize(),
                                    useThumbnail = true
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0x1814080A),
                                                    Color(0xE6200609)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(FestSpacing.md)
                                ) {
                                    Surface(
                                        color = BhuSaffronDeep,
                                        shape = FestDimens.PillShape
                                    ) {
                                        Text(
                                            text = stringResource(R.string.day_label, item.day),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = FestSpacing.sm, vertical = FestSpacing.xxs)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.caption.isNotBlank()) {
                                        Text(
                                            text = item.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFFDF6EA),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (featuredGallery.size > 1) {
                    Spacer(modifier = Modifier.height(FestSpacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(featuredGallery.size) { idx ->
                            val selected = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 18.dp else 8.dp, height = 8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) KashiGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Quick-Access Service Grid
        item {
            FestSectionHeader(title = stringResource(R.string.quick_access))
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            BoxWithConstraints {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)) {
                    tiles.chunked(columns).forEach { rowTiles ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                        ) {
                            rowTiles.forEach { tile ->
                                ServiceGridCard(
                                    tile = tile,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            repeat(columns - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Registration Deadlines & Fee Summary Card
        if (false && officialContent.registration.provisionalDeadline.isNotBlank()) {
            item {
                val reg = officialContent.registration
                FestCard(
                    onClick = onNavigateToRegistration,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                    ) {
                        FestSectionHeader(
                            title = stringResource(R.string.registration_title),
                            icon = Icons.Sharp.AccountBalance
                        )
                        Spacer(modifier = Modifier.height(FestSpacing.xxs))
                        Text(
                            text = "Provisional entry by ${reg.provisionalDeadline} • Detailed entry by ${reg.detailedEntryDeadline}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Fee: Rs ${reg.feePerIndividualINR}/person (${reg.feeAppliesTo}) • Caution deposit: Rs ${reg.cautionDepositINR}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Featured Highlights Carousel
        item {
            FestSectionHeader(title = stringResource(R.string.featured_highlights))
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            StateContainer(
                state = highlightsState,
                emptyMessage = stringResource(R.string.highlights_empty_placeholder)
            ) { highlights ->
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.sm)
                ) {
                    items(highlights, key = { it.id }) { highlight ->
                        Card(
                            modifier = Modifier
                                .width(272.dp)
                                .clip(FestDimens.CardShape)
                                .clickable { onOpenEvent(highlight.eventId) }
                                .testTag("highlight_card_${highlight.id}"),
                            shape = FestDimens.CardShape,
                            colors = FestCardDefaults.colors(),
                            elevation = FestCardDefaults.elevation(),
                            border = FestCardDefaults.border()
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = FestArtwork.highlightBannerRes(highlight.order)),
                                    contentDescription = highlight.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(128.dp)
                                )
                                Column(modifier = Modifier.padding(FestSpacing.md)) {
                                    Text(
                                        text = highlight.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(FestSpacing.xxs))
                                    Text(
                                        text = highlight.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Official Festival Contacts Section (all 4 brochure contacts)
        item {
            FestCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                borderColor = AlertCrimson.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AlertCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Sharp.Emergency,
                                contentDescription = stringResource(R.string.tile_emergency),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(FestSpacing.sm))
                        Text(
                            text = stringResource(R.string.emergency_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (officialContent.contacts.isNotEmpty()) {
                        officialContent.contacts.forEach { contact ->
                            FestCard(containerColor = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(FestSpacing.sm),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = contact.role,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!contact.phone.isNullOrBlank()) {
                                            Text(
                                                text = contact.phone,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AlertCrimson,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        } else if (!contact.email.isNullOrBlank()) {
                                            Text(
                                                text = contact.email,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                                    val phone = contact.phone
                                    val email = contact.email
                                    if (!phone.isNullOrBlank()) {
                                        Button(
                                            onClick = { dialPhoneNumber(context, phone, onError = onShowMessage) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AlertCrimson,
                                                contentColor = Color.White
                                            ),
                                            shape = FestDimens.CardShape,
                                            modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                                        ) {
                                            Icon(Icons.Sharp.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                            Text(stringResource(R.string.call_now))
                                        }
                                    } else if (!email.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { openEmailAddress(context, email, officialContent.festival.brandName, onError = onShowMessage) },
                                            shape = FestDimens.CardShape,
                                            modifier = Modifier.heightIn(min = FestDimens.MinTouchTarget)
                                        ) {
                                            Icon(Icons.Sharp.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(FestSpacing.xxs))
                                            Text(stringResource(R.string.email_now))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val topContacts = (emergencyContactsState as? UiState.Success)?.data?.take(3).orEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                        ) {
                            topContacts.forEach { contact ->
                                Button(
                                    onClick = { dialPhoneNumber(context, contact.phone, onError = onShowMessage) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AlertCrimson,
                                        contentColor = Color.White
                                    ),
                                    shape = FestDimens.CardShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = FestDimens.MinTouchTarget)
                                        .testTag("home_sos_${contact.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Sharp.Call,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(FestSpacing.xs))
                                    Text(
                                        text = contact.label.substringBefore("(").trim(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // BHU Emergency Contact Numbers
        item {
            FestCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                borderColor = AlertCrimson.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(FestSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                ) {
                    FestSectionHeader(
                        title = "BHU Emergency Contact Numbers",
                        icon = Icons.Sharp.Emergency
                    )
                    val bhuEmergencyGroups = listOf(
                        "1. Chief Proctor Office, BHU" to listOf("0542 2369 134", "0542 2369 242", "+91 88872 55334"),
                        "2. B.H.U. Control Room" to listOf("0542 2369 242"),
                        "3. S.S.H. Emergency Ward" to listOf("0542 2309 308", "0542 2309 309"),
                        "4. Ambulance BHU" to listOf("0542 2369 088", "0542 2369 033")
                    )
                    bhuEmergencyGroups.forEach { (title, phones) ->
                        FestCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(FestSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(FestSpacing.xxs)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                                androidx.compose.foundation.layout.FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(FestSpacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                                ) {
                                    phones.forEach { phone ->
                                        Button(
                                            onClick = { dialPhoneNumber(context, phone, onError = onShowMessage) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = AlertCrimson,
                                                contentColor = Color.White
                                            ),
                                            shape = FestDimens.PillShape
                                        ) {
                                            Icon(
                                                imageVector = Icons.Sharp.Call,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(phone, style = MaterialTheme.typography.labelMedium)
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
}

@Composable
private fun ServiceGridCard(
    tile: QuickServiceTile,
    modifier: Modifier = Modifier
) {
    val iconBg = if (tile.isEmergency) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    }
    val iconTint = if (tile.isEmergency) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier
            .heightIn(min = 128.dp)
            .clip(FestDimens.CardShape)
            .clickable(onClick = tile.onClick)
            .testTag(tile.testTag),
        shape = FestDimens.CardShape,
        colors = FestCardDefaults.colors(),
        elevation = FestCardDefaults.elevation(),
        border = if (tile.isEmergency) {
            BorderStroke(FestDimens.BorderWidth, AlertCrimson.copy(alpha = 0.4f))
        } else {
            FestCardDefaults.border()
        }
    ) {
        Column(modifier = Modifier.padding(FestSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(FestDimens.CardShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (tile.badgeCount > 0) {
                    Badge(containerColor = AlertCrimson, contentColor = Color.White) {
                        Text(tile.badgeCount.toString())
                    }
                }
            }
            Spacer(modifier = Modifier.height(FestSpacing.sm))
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
