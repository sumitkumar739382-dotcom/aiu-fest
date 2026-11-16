package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.Highlight
import com.example.data.model.RoleGuard
import com.example.ui.components.StateContainer
import com.example.ui.components.dialPhoneNumber
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BhuMaroon
import com.example.ui.theme.BhuSaffron
import com.example.ui.viewmodel.StaffSessionState
import com.example.ui.viewmodel.UiState

private data class QuickServiceTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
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
    onOpenEvent: (String) -> Unit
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
                icon = Icons.Rounded.Event,
                accent = BhuMaroon,
                testTag = "tile_events",
                onClick = onNavigateToEvents
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_venues),
                subtitle = stringResource(R.string.tile_venues_sub),
                icon = Icons.Rounded.LocationOn,
                accent = BhuSaffron,
                testTag = "tile_venues",
                onClick = onNavigateToVenues
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_notices),
                subtitle = stringResource(R.string.tile_notices_sub),
                icon = Icons.Rounded.Campaign,
                accent = BhuMaroon,
                badgeCount = unreadNoticesCount,
                testTag = "tile_notices",
                onClick = onNavigateToNotices
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_emergency),
                subtitle = stringResource(R.string.tile_emergency_sub),
                icon = Icons.Rounded.Emergency,
                accent = AlertCrimson,
                testTag = "tile_emergency",
                onClick = onNavigateToHelp
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_schedule),
                subtitle = stringResource(R.string.tile_schedule_sub),
                icon = Icons.Rounded.BookmarkAdded,
                accent = BhuSaffron,
                testTag = "tile_schedule",
                onClick = onNavigateToSettings
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_contingents),
                subtitle = stringResource(R.string.tile_contingents_sub),
                icon = Icons.Rounded.Groups,
                accent = BhuMaroon,
                testTag = "tile_contingents",
                onClick = onNavigateToHelp
            )
        )
        add(
            QuickServiceTile(
                title = stringResource(R.string.tile_settings),
                subtitle = stringResource(R.string.tile_settings_sub),
                icon = Icons.Rounded.Settings,
                accent = BhuSaffron,
                testTag = "tile_settings",
                onClick = onNavigateToSettings
            )
        )
        if (isStaffAdmin) {
            add(
                QuickServiceTile(
                    title = stringResource(R.string.tile_admin),
                    subtitle = stringResource(R.string.tile_admin_sub),
                    icon = Icons.Rounded.AdminPanelSettings,
                    accent = BhuMaroon,
                    testTag = "tile_admin",
                    onClick = onNavigateToAdmin
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (appConfig.minSupportedVersionCode > com.example.BuildConfig.VERSION_CODE) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_required_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.update_required_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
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
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(10.dp))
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

        // Welcome Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.height(215.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bhu_hero_banner),
                        contentDescription = "Banaras Hindu University Campus Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x331E090D),
                                        Color(0xD94B0F18)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Surface(
                            color = BhuSaffron,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = stringResource(R.string.fest_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.welcome_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (myContingent != null) {
                                "${myContingent.universityName} (${myContingent.state})"
                            } else {
                                stringResource(R.string.welcome_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFBF4E6),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Namaste BHU style Quick-Access Service Grid
        item {
            Text(
                text = stringResource(R.string.quick_access),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            BoxWithConstraints {
                val columns = if (maxWidth >= 600.dp) 4 else 2
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tiles.chunked(columns).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                ServiceGridCard(
                                    tile = tile,
                                    modifier = Modifier.weight(1f)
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

        // Featured Highlights Carousel
        item {
            Text(
                text = stringResource(R.string.featured_highlights),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            StateContainer(
                state = highlightsState,
                emptyMessage = stringResource(R.string.empty_results)
            ) { highlights ->
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(highlights, key = { it.id }) { highlight ->
                        val imageRes = if (highlight.order % 2 == 1) {
                            R.drawable.img_cultural_music_dance
                        } else {
                            R.drawable.img_theatre_literary_arts
                        }
                        Card(
                            modifier = Modifier
                                .width(270.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenEvent(highlight.eventId) }
                                .testTag("highlight_card_${highlight.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = imageRes),
                                    contentDescription = highlight.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(124.dp)
                                )
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = highlight.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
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

        // Prominent Namaste BHU Emergency SOS Section
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AlertCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Emergency,
                                contentDescription = "Emergency SOS",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.emergency_banner_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val topContacts = (emergencyContactsState as? UiState.Success)?.data?.take(2).orEmpty()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        topContacts.forEach { contact ->
                            Button(
                                onClick = { dialPhoneNumber(context, contact.phone) },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_sos_${contact.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = contact.label.substringBefore("(").trim(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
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
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = tile.onClick)
            .testTag(tile.testTag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tile.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = tile.title,
                        tint = tile.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (tile.badgeCount > 0) {
                    Badge(containerColor = AlertCrimson, contentColor = Color.White) {
                        Text(tile.badgeCount.toString())
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
