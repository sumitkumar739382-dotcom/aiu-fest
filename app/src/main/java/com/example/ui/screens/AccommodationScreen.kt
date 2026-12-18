package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.sharp.Hotel
import androidx.compose.material.icons.sharp.LocationOn
import androidx.compose.material.icons.sharp.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FestCard
import com.example.ui.components.FestSectionHeader
import com.example.ui.theme.FestDimens
import com.example.ui.theme.FestSpacing

private data class HostelInfo(
    val id: String,
    val name: String,
    @DrawableRes val imageRes: Int?,
    val mapsUrl: String
)

private val HOSTELS = listOf(
    HostelInfo(
        id = "birla_a",
        name = "Birla A Hostel",
        imageRes = R.drawable.hostel_birla,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Birla+A+Hostel+BHU+Varanasi"
    ),
    HostelInfo(
        id = "birla_c",
        name = "Birla C Hostel",
        imageRes = R.drawable.hostel_birla,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Birla+C+Hostel+BHU+Varanasi"
    ),
    HostelInfo(
        id = "svbp",
        name = "Sardar Vallabhbhai Patel (SVBP) Hostel",
        imageRes = R.drawable.hostel_svbp,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=SVBP+Hostel+BHU+Varanasi"
    ),
    HostelInfo(
        id = "and",
        name = "Acharya Narendra Dev (AND) Hostel",
        imageRes = R.drawable.hostel_and,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=AND+Hostel+BHU+Varanasi"
    ),
    HostelInfo(
        id = "rrmr",
        name = "Raja Ram Mohan Roy (RRMR) Hostel",
        imageRes = R.drawable.hostel_rrmr,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Raja+Ram+Mohan+Roy+Hostel+BHU"
    ),
    HostelInfo(
        id = "bhabha",
        name = "Bhabha Hostel",
        imageRes = R.drawable.hostel_bhabha,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Bhabha+Hostel+BHU+Varanasi"
    ),
    HostelInfo(
        id = "brajnath",
        name = "Pandit Brajnath Hostel",
        imageRes = R.drawable.hostel_brajnath,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Pt+Brajnath+Hostel+BHU"
    ),
    HostelInfo(
        id = "new_intl_boys",
        name = "New International Boys Hostel",
        imageRes = R.drawable.hostel_new_intl_boys,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=New+International+Boys+Hostel+BHU"
    ),
    HostelInfo(
        id = "moona_devi",
        name = "Moona Devi Hostel",
        imageRes = R.drawable.hostel_moona_devi,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=Moona+Devi+Hostel+BHU"
    ),
    HostelInfo(
        id = "new_pg_girls",
        name = "New Postgraduate Girls Hostel",
        imageRes = R.drawable.hostel_new_pg_girls,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=New+PG+Girls+Hostel+BHU"
    ),
    HostelInfo(
        id = "new_intl_girls",
        name = "New International Girls Hostel",
        imageRes = R.drawable.hostel_new_intl_girls,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=New+International+Girls+Hostel+BHU"
    ),
    HostelInfo(
        id = "new_phd_girls",
        name = "New Ph.D. Girls Hostel",
        imageRes = null,
        mapsUrl = "https://www.google.com/maps/search/?api=1&query=New+PhD+Girls+Hostel+BHU"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccommodationScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Accommodation", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Sharp.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(FestSpacing.md),
            verticalArrangement = Arrangement.spacedBy(FestSpacing.sm)
        ) {
            item {
                FestCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier.padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        FestSectionHeader(
                            title = "BHU Hostels — Accommodation",
                            icon = Icons.Sharp.Hotel,
                            trailing = "${HOSTELS.size}"
                        )
                        Text(
                            text = "The following list compiles the 12 BHU hostels identified for the festival. Tap \"Open Google Maps\" to view the corresponding map search.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Note: Map links open Google Maps search results for each hostel name; they are not guaranteed to be individually verified map pins.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            itemsIndexed(HOSTELS, key = { _, h -> h.id }) { idx, hostel ->
                FestCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(FestSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(FestSpacing.xs)
                    ) {
                        if (hostel.imageRes != null) {
                            Image(
                                painter = painterResource(id = hostel.imageRes),
                                contentDescription = hostel.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(FestDimens.CardShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, FestDimens.CardShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(FestDimens.CardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, FestDimens.CardShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Sharp.PhotoLibrary,
                                        contentDescription = "Hostel photo placeholder",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Hostel photo placeholder",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${idx + 1}. ${hostel.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Banaras Hindu University, Varanasi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(hostel.mapsUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                }
                            },
                            shape = FestDimens.PillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF7941D),
                                contentColor = Color(0xFF3A1A1A)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = FestDimens.MinTouchTarget)
                        ) {
                            Icon(Icons.Sharp.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Google Maps", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
